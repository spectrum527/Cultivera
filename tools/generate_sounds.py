"""Synthesize short transient effects from damped resonances. Requires ffmpeg with libvorbis."""

from pathlib import Path
import json
import math
import os
import random
import struct
import subprocess

ROOT = Path(__file__).resolve().parents[1] / "assets/cvera"
folder = ROOT / "sounds"
folder.mkdir(parents=True, exist_ok=True)
rate = 44100
# Start time, resonant frequency, amplitude, decay time, frequency slide and noise component.
cues = {
    "seal": [
        (0, 180, 0.5, 0.045, -350, 0.19),
        (0.055, 740, 0.27, 0.045, 1100, 0.02),
        (0.095, 310, 0.22, 0.04, -480, 0.11),
    ],
    "press": [
        (0, 165, 0.38, 0.055, -260, 0.2),
        (0.073, 680, 0.24, 0.055, -110, 0.09),
        (0.074, 1320, 0.1, 0.08, 0, 0.01),
    ],
    "chop": [
        (0, 340, 0.52, 0.024, -530, 0.38),
        (0.006, 220, 0.38, 0.035, 0, 0.12),
        (0.074, 540, 0.15, 0.021, 0, 0.26),
    ],
    "harvest": [
        (0, 1300, 0.14, 0.034, -380, 0.43),
        (0.033, 610, 0.29, 0.044, 2400, 0.18),
        (0.076, 910, 0.18, 0.03, -500, 0.23),
    ],
    "simmer": [
        (0, 310, 0.28, 0.038, 1800, 0.08),
        (0.059, 370, 0.21, 0.03, 2900, 0.05),
        (0.144, 460, 0.29, 0.038, 2500, 0.04),
    ],
}
for key, resonances in cues.items():
    randomizer = random.Random(key)
    samples = []
    for i in range(int(rate * 0.48)):
        value = 0
        for start, hz, amp, decay, slide, noise in resonances:
            t = i / rate - start
            if t < 0:
                continue
            wave = math.sin(2 * math.pi * t * (hz + slide * t / 2))
            value += (
                amp
                * math.exp(-t / decay)
                * min(t * 1800, 1)
                * (wave + noise * randomizer.uniform(-1, 1))
            )
        samples.append(int(max(-1, min(1, value)) * 31000))
    subprocess.run(
        [
            os.environ.get("FFMPEG", "ffmpeg"),
            "-v",
            "error",
            "-y",
            "-f",
            "s16le",
            "-ar",
            str(rate),
            "-ac",
            "1",
            "-i",
            "pipe:0",
            "-bitexact",
            "-codec:a",
            "libvorbis",
            "-q:a",
            "4",
            str(folder / (key + ".ogg")),
        ],
        input=struct.pack("<%dh" % len(samples), *samples),
        check=True,
    )
(ROOT / "sounds.json").write_text(
    json.dumps(
        {k: {"sounds": ["cvera:" + k], "subtitle": "subtitles.cvera." + k} for k in cues}, indent=2
    )
    + "\n"
)
