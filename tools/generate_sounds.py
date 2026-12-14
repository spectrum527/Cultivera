"""Synthesize seamless Cultivera machine loops and culinary action cues as mono Ogg Vorbis.

Uses ffmpeg (libvorbis) when available and working, falling back to a self-contained pure-Python
Vorbis I mono Ogg encoder so 22050 Hz mono Ogg Vorbis assets are always reproducible.
"""

from pathlib import Path
import array
import hashlib
import json
import math
import os
import random
import shutil
import struct
import subprocess

ROOT = Path(__file__).resolve().parents[1] / "assets/cvera"
SOUNDS_DIR = ROOT / "sounds"
RATE = 22050
TAU = math.tau

# Ordered event catalog: sound event key -> relative sound path (without .ogg).
EVENTS = {
    "harvest": "harvest",
    "seal": "seal",
    "seal_iron": "seal_iron",
    "unseal": "unseal",
    "machine.cultivate": "machine/cultivate",
    "machine.churn": "machine/churn",
    "machine.simmer": "machine/simmer",
    "machine.sizzle": "machine/sizzle",
    "machine.chop": "machine/chop",
    "machine.press": "machine/press",
    "machine.juice": "machine/juice",
    "machine.blend": "machine/blend",
    "machine.distill": "machine/distill",
    "machine.rectify": "machine/rectify",
}

# Legacy SoundEvent aliases retained so Forge 1.19.2/1.20.1 saves upgrade without missing entries.
ALIASES = {
    "chop": "machine/chop",
    "press": "machine/press",
    "simmer": "machine/simmer",
}


class _Biquad:
    """Simple RBJ biquad filter for shaping natural acoustic spectra."""

    def __init__(self, mode, freq, q=0.707, sr=RATE):
        w0 = TAU * max(20.0, min(sr * 0.46, freq)) / sr
        cw = math.cos(w0)
        sw = math.sin(w0)
        alpha = sw / (2.0 * max(0.1, q))
        if mode == "lp":
            b0, b1, b2 = (1 - cw) / 2, 1 - cw, (1 - cw) / 2
        elif mode == "hp":
            b0, b1, b2 = (1 + cw) / 2, -(1 + cw), (1 + cw) / 2
        else:  # bandpass (constant skirt gain -> peak Q)
            b0, b1, b2 = alpha, 0.0, -alpha
        a0 = 1 + alpha
        self.b0 = b0 / a0
        self.b1 = b1 / a0
        self.b2 = b2 / a0
        self.a1 = (-2 * cw) / a0
        self.a2 = (1 - alpha) / a0
        self.x1 = self.x2 = self.y1 = self.y2 = 0.0

    def step(self, x):
        y = (
            self.b0 * x
            + self.b1 * self.x1
            + self.b2 * self.x2
            - self.a1 * self.y1
            - self.a2 * self.y2
        )
        self.x2, self.x1 = self.x1, x
        self.y2, self.y1 = self.y1, y
        return y


def _periodic_hz(target_hz, seconds):
    return max(1, round(target_hz * seconds)) / seconds


def _loop_noise(rng, count, filt_fn, overlap=3600):
    """Render filtered noise with an equal-power circular crossfade for click-free looping."""
    warmup = 1024
    total = warmup + count + overlap
    raw = [filt_fn(rng.uniform(-1.0, 1.0)) for _ in range(total)]
    body = raw[warmup : warmup + count]
    tail = raw[warmup + count : warmup + count + overlap]
    for i in range(overlap):
        u = i / overlap
        body[i] = body[i] * math.sin(0.5 * math.pi * u) + tail[i] * math.cos(0.5 * math.pi * u)
    return body


def _add_circular(buf, start_idx, samples):
    n = len(buf)
    for i, val in enumerate(samples):
        buf[(start_idx + i) % n] += val


def _normalize(buf, target_rms=None, max_peak=0.72):
    peak = max((abs(v) for v in buf), default=0.0)
    if peak < 1e-9:
        return buf
    scale = max_peak / peak
    if target_rms is not None:
        rms = math.sqrt(sum(v * v for v in buf) / len(buf))
        if rms > 1e-9:
            scale = min(scale, target_rms / rms)
    return [max(-0.92, min(0.92, v * scale)) for v in buf]


def _loop_finalize(buf, target_rms=None, max_peak=0.72):
    out = _normalize(buf, target_rms=target_rms, max_peak=max_peak)
    # Short 12 ms edge taper matches Vorbis MDCT framing so OpenAL loops have zero boundary click.
    edge = max(1, int(0.012 * RATE))
    n = len(out)
    for i in range(min(edge, n // 2)):
        w = 0.5 - 0.5 * math.cos(math.pi * i / edge)
        out[i] *= w
        out[n - 1 - i] *= w
    return out
def _fade_edges(buf, attack_s=0.006, release_s=0.04):
    n = len(buf)
    a = max(1, int(attack_s * RATE))
    r = max(1, int(release_s * RATE))
    for i in range(min(a, n)):
        buf[i] *= i / a
    for i in range(min(r, n)):
        buf[n - 1 - i] *= i / r
    return buf


def _to_pcm(buf):
    out = array.array("h", (round(32767 * max(-0.95, min(0.95, v))) for v in buf))
    return out.tobytes()


# ---------------------------------------------------------------------------
# Continuous seamless machine loops (2.4 s each)
# ---------------------------------------------------------------------------


def _loop_cultivate(rng):
    """Organic chamber: warm hydroponic pump hum + soft circulating mist/trickle."""
    secs = 2.4
    n = round(secs * RATE)
    f0 = _periodic_hz(95.0, secs)
    f_lfo = _periodic_hz(0.83, secs)
    bp_mist = _Biquad("bp", 1550.0, 1.0)
    lp_water = _Biquad("lp", 680.0, 0.7)
    mist = _loop_noise(rng, n, bp_mist.step)
    flow = _loop_noise(rng, n, lp_water.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        swell = 0.85 + 0.15 * math.sin(TAU * f_lfo * t)
        hum = 0.24 * math.sin(TAU * f0 * t) + 0.08 * math.sin(TAU * 2 * f0 * t + 0.4)
        buf[i] = hum + (0.28 * mist[i] + 0.22 * flow[i]) * swell
    # Occasional delicate hydroponic water droplets.
    for k in range(7):
        start = int(((k + 0.2 + rng.uniform(-0.12, 0.12)) / 7.0) * n) % n
        base_f = rng.uniform(760.0, 1080.0)
        amp = rng.uniform(0.055, 0.095)
        dur = int(0.042 * RATE)
        drop = []
        phase = 0.0
        for j in range(dur):
            tj = j / RATE
            inst_f = base_f * (1.0 + 0.42 * (tj / 0.042))
            phase += TAU * inst_f / RATE
            env = min(1.0, tj / 0.004) * math.exp(-tj / 0.011)
            drop.append(amp * env * math.sin(phase))
        _add_circular(buf, start, drop)
    return _loop_finalize(buf, target_rms=0.155, max_peak=0.62)


def _loop_churn(rng):
    """Soil enricher: slow rhythmic composter drum rumble + earthy granular tumbling."""
    secs = 2.4
    n = round(secs * RATE)
    f_motor = _periodic_hz(66.0, secs)
    f_drum = _periodic_hz(1.667, secs)  # 4 gentle turns per 2.4s
    bp_earth = _Biquad("bp", 420.0, 1.1)
    bp_grit = _Biquad("bp", 1350.0, 1.4)
    earth = _loop_noise(rng, n, bp_earth.step)
    grit = _loop_noise(rng, n, bp_grit.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        cadence = 0.62 + 0.38 * math.sin(TAU * f_drum * t)
        motor = (
            0.28 * math.sin(TAU * f_motor * t)
            + 0.14 * math.sin(TAU * 2 * f_motor * t + 0.5)
            + 0.06 * math.sin(TAU * 3 * f_motor * t)
        ) * (0.82 + 0.18 * math.cos(TAU * f_drum * t))
        buf[i] = motor + (0.68 * earth[i] + 0.24 * grit[i]) * cadence
    # Soft damped tumbling clods synchronized to each quarter turn.
    for k in range(12):
        start = int(((k + rng.uniform(0.05, 0.45)) / 12.0) * n) % n
        dur = int(0.055 * RATE)
        bf = _Biquad("bp", rng.uniform(220.0, 520.0), 1.8)
        amp = rng.uniform(0.18, 0.32)
        clod = [
            amp * min(1.0, (j / RATE) / 0.008) * math.exp(-(j / RATE) / 0.018) * bf.step(rng.uniform(-1, 1))
            for j in range(dur)
        ]
        _add_circular(buf, start, clod)
    return _loop_finalize(buf, target_rms=0.17, max_peak=0.68)


def _loop_simmer(rng):
    """Electric pot & porridge cooker: warm simmering broth + soft organic liquid bubbles."""
    secs = 2.4
    n = round(secs * RATE)
    f_heat = _periodic_hz(80.0, secs)
    bp_boil = _Biquad("bp", 390.0, 0.9)
    bp_steam = _Biquad("bp", 2600.0, 0.85)
    boil = _loop_noise(rng, n, bp_boil.step)
    steam = _loop_noise(rng, n, bp_steam.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        swell = 0.84 + 0.16 * math.sin(TAU * _periodic_hz(1.25, secs) * t)
        buf[i] = 0.07 * math.sin(TAU * f_heat * t) + (0.48 * boil[i] + 0.14 * steam[i]) * swell
    # Natural low-pitched soft liquid bubbles (gentle blup, never shrill chirps).
    for k in range(18):
        start = int(((k + rng.uniform(0.05, 0.85)) / 18.0) * n) % n
        f_start = rng.uniform(165.0, 310.0)
        dur_s = rng.uniform(0.032, 0.058)
        dur = int(dur_s * RATE)
        amp = rng.uniform(0.14, 0.28)
        bf = _Biquad("bp", f_start * 1.6, 1.5)
        bubble = []
        phase = 0.0
        for j in range(dur):
            tj = j / RATE
            frac = tj / dur_s
            inst_f = f_start * (1.0 + 0.36 * frac * frac)
            phase += TAU * inst_f / RATE
            env = math.sin(math.pi * min(1.0, tj / 0.008) * 0.5) * math.exp(-tj / (dur_s * 0.36))
            tone = 0.72 * math.sin(phase) + 0.28 * bf.step(rng.uniform(-1, 1))
            bubble.append(amp * env * tone)
        _add_circular(buf, start, bubble)
    return _loop_finalize(buf, target_rms=0.165, max_peak=0.68)


def _loop_sizzle(rng):
    """Electric skillet: lively pan-frying sizzle hiss + rapid crisp oil crackles."""
    secs = 2.4
    n = round(secs * RATE)
    f_hum = _periodic_hz(100.0, secs)
    f_mod1 = _periodic_hz(2.083, secs)
    f_mod2 = _periodic_hz(3.75, secs)
    bp_sizzle = _Biquad("bp", 4200.0, 0.65)
    bp_body = _Biquad("bp", 1650.0, 0.9)
    sizz = _loop_noise(rng, n, bp_sizzle.step)
    body = _loop_noise(rng, n, bp_body.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        mod = 0.80 + 0.12 * math.sin(TAU * f_mod1 * t) + 0.08 * math.cos(TAU * f_mod2 * t)
        buf[i] = 0.05 * math.sin(TAU * f_hum * t) + (0.58 * sizz[i] + 0.26 * body[i]) * mod
    # Crisp rapid pan oil crackles and spatters.
    for k in range(44):
        start = int(((k + rng.uniform(0.0, 0.95)) / 44.0) * n) % n
        dur = int(rng.uniform(0.004, 0.011) * RATE)
        bf = _Biquad("bp", rng.uniform(2800.0, 6600.0), 1.4)
        amp = rng.uniform(0.32, 0.72)
        crackle = [
            amp * math.exp(-(j / RATE) / 0.0028) * bf.step(rng.uniform(-1.0, 1.0))
            for j in range(dur)
        ]
        _add_circular(buf, start, crackle)
    return _loop_finalize(buf, target_rms=0.165, max_peak=0.72)


def _loop_chop(rng):
    """Electric cutting board: crisp rhythmic chef-knife chops on a hardwood board."""
    secs = 2.4
    n = round(secs * RATE)
    f_motor = _periodic_hz(115.0, secs)
    bp_air = _Biquad("bp", 1200.0, 1.2)
    air = _loop_noise(rng, n, bp_air.step)
    buf = [
        0.045 * math.sin(TAU * f_motor * (i / RATE)) + 0.025 * air[i]
        for i in range(n)
    ]
    chops = 8  # ~3.33 chops/sec: lively, steady culinary prep cadence
    for k in range(chops):
        jitter = rng.uniform(-0.012, 0.012)
        start = int((((k + 0.5) / chops) * secs + jitter) * RATE) % n
        pitch = rng.uniform(0.92, 1.09)
        amp = rng.uniform(0.75, 1.0)
        # Brief vegetable slice just before board impact (12 ms) + crisp hardwood knock (65 ms).
        slice_len = int(0.014 * RATE)
        knock_len = int(0.068 * RATE)
        bf_slice = _Biquad("bp", 3100.0 * pitch, 1.1)
        bf_imp = _Biquad("bp", 1450.0 * pitch, 1.3)
        hit = [0.0] * (slice_len + knock_len)
        for j in range(slice_len):
            u = j / slice_len
            hit[j] += 0.24 * amp * math.sin(math.pi * u) * bf_slice.step(rng.uniform(-1.0, 1.0))
        for j in range(knock_len):
            tj = j / RATE
            # Hollow oak/maple board modal resonances (stationary frequencies, zero chirp).
            w1 = 0.56 * math.sin(TAU * 255.0 * pitch * tj) * math.exp(-tj / 0.016)
            w2 = 0.34 * math.sin(TAU * 540.0 * pitch * tj + 0.6) * math.exp(-tj / 0.010)
            w3 = 0.16 * math.sin(TAU * 1160.0 * pitch * tj + 1.1) * math.exp(-tj / 0.005)
            snap = 0.42 * bf_imp.step(rng.uniform(-1.0, 1.0)) * math.exp(-tj / 0.0045)
            env = min(1.0, tj / 0.0012)
            hit[slice_len + j] += amp * env * (w1 + w2 + w3 + snap)
        _add_circular(buf, start, hit)
    return _loop_finalize(buf, target_rms=0.165, max_peak=0.74)


def _loop_press(rng):
    """Can shaper: rhythmic hydraulic press stroke + crisp sheet-metal stamping + pneumatic hiss."""
    secs = 2.4
    n = round(secs * RATE)
    f_base = _periodic_hz(80.0, secs)
    bp_hyd = _Biquad("bp", 620.0, 1.3)
    bp_air = _Biquad("bp", 2600.0, 0.9)
    hyd = _loop_noise(rng, n, bp_hyd.step)
    air = _loop_noise(rng, n, bp_air.step)
    buf = [0.0] * n
    cycles = 2
    cycle_s = secs / cycles
    for i in range(n):
        t = i / RATE
        ct = t % cycle_s
        # Hydraulic stroke ramps up to impact at ct=0.42s, exhaust hiss at 0.52..0.82s.
        stroke = 0.45 + 0.55 * (ct / 0.42) if ct < 0.42 else 0.35
        exhaust = (
            math.sin(math.pi * (ct - 0.50) / 0.30)
            if 0.50 <= ct <= 0.80
            else 0.0
        )
        hum = (0.20 * math.sin(TAU * f_base * t) + 0.09 * math.sin(TAU * 2 * f_base * t)) * stroke
        buf[i] = hum + 0.20 * hyd[i] * stroke + 0.32 * air[i] * exhaust
    for k in range(cycles):
        impact_i = int((k * cycle_s + 0.42) * RATE) % n
        dur = int(0.11 * RATE)
        bf_clank = _Biquad("bp", 1800.0, 1.4)
        stamp = []
        for j in range(dur):
            tj = j / RATE
            env = min(1.0, tj / 0.0018)
            thump = 0.65 * math.sin(TAU * 118.0 * tj) * math.exp(-tj / 0.022)
            tin1 = 0.28 * math.sin(TAU * 860.0 * tj) * math.exp(-tj / 0.032)
            tin2 = 0.16 * math.sin(TAU * 1590.0 * tj + 0.5) * math.exp(-tj / 0.020)
            clack = 0.48 * bf_clank.step(rng.uniform(-1.0, 1.0)) * math.exp(-tj / 0.007)
            stamp.append(env * (thump + tin1 + tin2 + clack))
        _add_circular(buf, impact_i, stamp)
    return _loop_finalize(buf, target_rms=0.17, max_peak=0.72)


def _loop_juice(rng):
    """Juicer: compact rotary extraction motor + wet pulpy squeezing and liquid flow."""
    secs = 2.4
    n = round(secs * RATE)
    f_motor = _periodic_hz(135.0, secs)
    f_auger = _periodic_hz(2.5, secs)  # 6 smooth press pulses per 2.4s
    bp_pulp = _Biquad("bp", 920.0, 1.0)
    bp_flow = _Biquad("bp", 2200.0, 0.9)
    pulp = _loop_noise(rng, n, bp_pulp.step)
    flow = _loop_noise(rng, n, bp_flow.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        pulse = 0.72 + 0.28 * math.sin(TAU * f_auger * t)
        motor = (
            0.22 * math.sin(TAU * f_motor * t)
            + 0.11 * math.sin(TAU * 2 * f_motor * t + 0.4)
            + 0.05 * math.sin(TAU * 3 * f_motor * t)
        ) * (0.85 + 0.15 * math.cos(TAU * f_auger * t))
        buf[i] = motor + (0.42 * pulp[i] + 0.26 * flow[i]) * pulse
    # Soft wet juice droplets trickling into the tank.
    for k in range(10):
        start = int(((k + rng.uniform(0.1, 0.8)) / 10.0) * n) % n
        base_f = rng.uniform(420.0, 740.0)
        dur = int(0.036 * RATE)
        phase = 0.0
        drop = []
        for j in range(dur):
            tj = j / RATE
            phase += TAU * base_f * (1.0 + 0.35 * (tj / 0.036)) / RATE
            env = min(1.0, tj / 0.004) * math.exp(-tj / 0.011)
            drop.append(0.12 * env * math.sin(phase))
        _add_circular(buf, start, drop)
    return _loop_finalize(buf, target_rms=0.165, max_peak=0.68)


def _loop_blend(rng):
    """Food processor: smooth high-speed kitchen blender/mill blade whir + vortex."""
    secs = 2.4
    n = round(secs * RATE)
    f_motor = _periodic_hz(205.0, secs)
    f_blade = _periodic_hz(12.5, secs)
    f_swirl = _periodic_hz(1.667, secs)
    bp_vortex = _Biquad("bp", 1700.0, 0.85)
    bp_grit = _Biquad("bp", 3400.0, 1.1)
    vortex = _loop_noise(rng, n, bp_vortex.step)
    grit = _loop_noise(rng, n, bp_grit.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        swirl = 0.84 + 0.16 * math.sin(TAU * f_swirl * t)
        blade_mod = 0.86 + 0.14 * math.sin(TAU * f_blade * t)
        whir = (
            0.22 * math.sin(TAU * f_motor * t + 0.25 * math.sin(TAU * f_blade * t))
            + 0.14 * math.sin(TAU * 2 * f_motor * t + 0.3)
            + 0.07 * math.sin(TAU * 3 * f_motor * t)
        ) * blade_mod
        buf[i] = (whir + 0.36 * vortex[i] + 0.16 * grit[i]) * swirl
    return _loop_finalize(buf, target_rms=0.165, max_peak=0.68)


def _loop_distill(rng):
    """Distiller: warm alembic boiler + resonant copper/glass percolation + soft steam."""
    secs = 2.4
    n = round(secs * RATE)
    f_boiler = _periodic_hz(88.0, secs)
    bp_vapor = _Biquad("bp", 3000.0, 0.9)
    bp_boil = _Biquad("bp", 520.0, 1.0)
    vapor = _loop_noise(rng, n, bp_vapor.step)
    boil = _loop_noise(rng, n, bp_boil.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        swell = 0.86 + 0.14 * math.sin(TAU * _periodic_hz(0.833, secs) * t)
        hum = 0.16 * math.sin(TAU * f_boiler * t) + 0.06 * math.sin(TAU * 2 * f_boiler * t)
        buf[i] = hum + (0.28 * boil[i] + 0.22 * vapor[i]) * swell
    # Resonant alembic percolation bubbles + faint condenser drips.
    for k in range(14):
        start = int(((k + rng.uniform(0.08, 0.82)) / 14.0) * n) % n
        f0 = rng.uniform(270.0, 490.0)
        dur_s = rng.uniform(0.036, 0.060)
        dur = int(dur_s * RATE)
        amp = rng.uniform(0.14, 0.25)
        phase = 0.0
        perc = []
        for j in range(dur):
            tj = j / RATE
            frac = tj / dur_s
            phase += TAU * f0 * (1.0 + 0.40 * frac) / RATE
            env = min(1.0, tj / 0.005) * math.exp(-tj / (dur_s * 0.38))
            glass = 0.12 * math.sin(TAU * (f0 * 3.1) * tj) * math.exp(-tj / 0.012)
            perc.append(amp * (env * math.sin(phase) + glass))
        _add_circular(buf, start, perc)
    return _loop_finalize(buf, target_rms=0.16, max_peak=0.66)


def _loop_rectify(rng):
    """Rectifier: MV fractional column hum + pressurized vapor rush + crisp reflux ticks."""
    secs = 2.4
    n = round(secs * RATE)
    f_col = _periodic_hz(110.0, secs)
    f_swell = _periodic_hz(1.25, secs)
    bp_vapor = _Biquad("bp", 2800.0, 0.8)
    bp_col = _Biquad("bp", 780.0, 1.3)
    vapor = _loop_noise(rng, n, bp_vapor.step)
    col = _loop_noise(rng, n, bp_col.step)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        swell = 0.84 + 0.16 * math.sin(TAU * f_swell * t)
        hum = (
            0.22 * math.sin(TAU * f_col * t)
            + 0.11 * math.sin(TAU * 2 * f_col * t + 0.3)
            + 0.05 * math.sin(TAU * 3 * f_col * t)
        )
        buf[i] = hum + (0.34 * vapor[i] + 0.24 * col[i]) * swell
    # Delicate rhythmic reflux tray ticks inside the fractionating column.
    for k in range(16):
        start = int(((k + rng.uniform(0.1, 0.85)) / 16.0) * n) % n
        f0 = rng.uniform(620.0, 960.0)
        dur = int(0.026 * RATE)
        amp = rng.uniform(0.08, 0.14)
        tick = [
            amp * min(1.0, (j / RATE) / 0.0025) * math.exp(-(j / RATE) / 0.0075)
            * math.sin(TAU * f0 * (j / RATE))
            for j in range(dur)
        ]
        _add_circular(buf, start, tick)
    return _loop_finalize(buf, target_rms=0.16, max_peak=0.66)


# ---------------------------------------------------------------------------
# Short one-shot action cues (0.28 - 0.42 s)
# ---------------------------------------------------------------------------


def _cue_harvest(rng):
    """Natural foliage brush + crisp fresh stem snap."""
    secs = 0.28
    n = round(secs * RATE)
    bp_leaf = _Biquad("bp", 3200.0, 0.85)
    bp_snap = _Biquad("bp", 1500.0, 1.4)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        # Two gentle leaf rustle swells.
        rustle = (
            0.55 * math.exp(-((t - 0.045) / 0.032) ** 2)
            + 0.42 * math.exp(-((t - 0.135) / 0.042) ** 2)
        )
        val = rustle * bp_leaf.step(rng.uniform(-1.0, 1.0))
        # Crisp stem snap at t=0.065s.
        ts = t - 0.065
        if ts >= 0.0:
            snap_env = min(1.0, ts / 0.0015) * math.exp(-ts / 0.009)
            val += snap_env * (
                0.65 * bp_snap.step(rng.uniform(-1.0, 1.0))
                + 0.35 * math.sin(TAU * 620.0 * ts) * math.exp(-ts / 0.006)
            )
        buf[i] = val
    return _normalize(_fade_edges(buf, 0.004, 0.045), max_peak=0.76)


def _cue_seal_wood(rng):
    """Wooden barrel sealing: warm hollow oak thud + firm wooden bung seat."""
    secs = 0.40
    n = round(secs * RATE)
    bp_wood = _Biquad("bp", 680.0, 1.3)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        val = 0.0
        # Hollow wooden lid drop at t=0.0s.
        env1 = min(1.0, t / 0.003) * math.exp(-t / 0.045)
        val += env1 * (
            0.62 * math.sin(TAU * 132.0 * t)
            + 0.30 * math.sin(TAU * 248.0 * t + 0.5) * math.exp(-t / 0.025)
            + 0.28 * bp_wood.step(rng.uniform(-1.0, 1.0)) * math.exp(-t / 0.012)
        )
        # Firm wooden bung tap at t=0.105s.
        t2 = t - 0.105
        if t2 >= 0.0:
            env2 = min(1.0, t2 / 0.002) * math.exp(-t2 / 0.032)
            val += env2 * (
                0.55 * math.sin(TAU * 185.0 * t2)
                + 0.32 * math.sin(TAU * 430.0 * t2 + 0.3) * math.exp(-t2 / 0.014)
                + 0.24 * bp_wood.step(rng.uniform(-1.0, 1.0)) * math.exp(-t2 / 0.008)
            )
        buf[i] = val
    return _normalize(_fade_edges(buf, 0.003, 0.05), max_peak=0.78)


def _cue_seal_iron(rng):
    """Iron-hooped barrel sealing: heavy damped steel lid thump + crisp iron clamp latch."""
    secs = 0.42
    n = round(secs * RATE)
    bp_hit = _Biquad("bp", 1500.0, 1.3)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        val = 0.0
        # Heavy damped drum lid thud at t=0.0s.
        env1 = min(1.0, t / 0.002) * math.exp(-t / 0.048)
        val += env1 * (
            0.58 * math.sin(TAU * 112.0 * t)
            + 0.24 * math.sin(TAU * 580.0 * t) * math.exp(-t / 0.035)
            + 0.14 * math.sin(TAU * 1290.0 * t + 0.4) * math.exp(-t / 0.022)
            + 0.32 * bp_hit.step(rng.uniform(-1.0, 1.0)) * math.exp(-t / 0.010)
        )
        # Crisp iron latch snap at t=0.115s.
        t2 = t - 0.115
        if t2 >= 0.0:
            env2 = min(1.0, t2 / 0.0015) * math.exp(-t2 / 0.028)
            val += env2 * (
                0.42 * math.sin(TAU * 980.0 * t2)
                + 0.28 * math.sin(TAU * 2180.0 * t2 + 0.8) * math.exp(-t2 / 0.015)
                + 0.30 * bp_hit.step(rng.uniform(-1.0, 1.0)) * math.exp(-t2 / 0.006)
            )
        buf[i] = val
    return _normalize(_fade_edges(buf, 0.002, 0.05), max_peak=0.78)


def _cue_unseal(rng):
    """Barrel valve opening: crisp wooden tap turn + brief wine glug."""
    secs = 0.38
    n = round(secs * RATE)
    bp_tap = _Biquad("bp", 920.0, 1.4)
    bp_pour = _Biquad("bp", 1450.0, 0.9)
    buf = [0.0] * n
    for i in range(n):
        t = i / RATE
        val = 0.0
        # Tap turn click at t=0.0s.
        env_c = min(1.0, t / 0.002) * math.exp(-t / 0.018)
        val += env_c * (
            0.52 * math.sin(TAU * 320.0 * t)
            + 0.28 * math.sin(TAU * 680.0 * t + 0.4) * math.exp(-t / 0.010)
            + 0.34 * bp_tap.step(rng.uniform(-1.0, 1.0)) * math.exp(-t / 0.006)
        )
        # Short liquid pour rush (0.055..0.30s).
        if 0.055 <= t <= 0.31:
            u = (t - 0.055) / 0.255
            val += 0.32 * math.sin(math.pi * u) * bp_pour.step(rng.uniform(-1.0, 1.0))
        buf[i] = val
    # Three soft hollow glugs as liquid starts to flow.
    for idx, (t0, f0) in enumerate(((0.075, 240.0), (0.145, 275.0), (0.215, 315.0))):
        start = int(t0 * RATE)
        dur_s = 0.055
        dur = int(dur_s * RATE)
        phase = 0.0
        glug = []
        for j in range(dur):
            tj = j / RATE
            phase += TAU * f0 * (1.0 + 0.35 * (tj / dur_s)) / RATE
            env = min(1.0, tj / 0.006) * math.exp(-tj / 0.020)
            glug.append(0.32 * (1.0 - 0.12 * idx) * env * math.sin(phase))
        for j, s in enumerate(glug):
            if start + j < n:
                buf[start + j] += s
    return _normalize(_fade_edges(buf, 0.003, 0.05), max_peak=0.76)


SYNTH = {
    "harvest": _cue_harvest,
    "seal": _cue_seal_wood,
    "seal_iron": _cue_seal_iron,
    "unseal": _cue_unseal,
    "machine.cultivate": _loop_cultivate,
    "machine.churn": _loop_churn,
    "machine.simmer": _loop_simmer,
    "machine.sizzle": _loop_sizzle,
    "machine.chop": _loop_chop,
    "machine.press": _loop_press,
    "machine.juice": _loop_juice,
    "machine.blend": _loop_blend,
    "machine.distill": _loop_distill,
    "machine.rectify": _loop_rectify,
}


# ---------------------------------------------------------------------------
# Pure-Python Vorbis I mono Ogg fallback encoder (Vorbis I spec 9.2.5)
# ---------------------------------------------------------------------------

_FLOOR1_FROMDB = (
    1.0649863e-07, 1.1341951e-07, 1.2079015e-07, 1.2863978e-07,
    1.3699951e-07, 1.4590251e-07, 1.5538408e-07, 1.6548181e-07,
    1.7623575e-07, 1.8768855e-07, 1.9988561e-07, 2.1287530e-07,
    2.2670913e-07, 2.4144197e-07, 2.5713223e-07, 2.7384213e-07,
    2.9163793e-07, 3.1059021e-07, 3.3077411e-07, 3.5226968e-07,
    3.7516214e-07, 3.9954229e-07, 4.2550680e-07, 4.5315863e-07,
    4.8260743e-07, 5.1396998e-07, 5.4737065e-07, 5.8294187e-07,
    6.2082472e-07, 6.6116941e-07, 7.0413592e-07, 7.4989464e-07,
    7.9862701e-07, 8.5052630e-07, 9.0579828e-07, 9.6466216e-07,
    1.0273513e-06, 1.0941144e-06, 1.1652161e-06, 1.2409384e-06,
    1.3215816e-06, 1.4074654e-06, 1.4989305e-06, 1.5963394e-06,
    1.7000785e-06, 1.8105592e-06, 1.9282195e-06, 2.0535261e-06,
    2.1869758e-06, 2.3290978e-06, 2.4804557e-06, 2.6416497e-06,
    2.8133190e-06, 2.9961443e-06, 3.1908506e-06, 3.3982101e-06,
    3.6190449e-06, 3.8542308e-06, 4.1047004e-06, 4.3714470e-06,
    4.6555282e-06, 4.9580707e-06, 5.2802740e-06, 5.6234160e-06,
    5.9888572e-06, 6.3780469e-06, 6.7925283e-06, 7.2339451e-06,
    7.7040476e-06, 8.2047000e-06, 8.7378876e-06, 9.3057248e-06,
    9.9104632e-06, 1.0554501e-05, 1.1240392e-05, 1.1970856e-05,
    1.2748789e-05, 1.3577278e-05, 1.4459606e-05, 1.5399272e-05,
    1.6400004e-05, 1.7465768e-05, 1.8600792e-05, 1.9809576e-05,
    2.1096914e-05, 2.2467911e-05, 2.3928002e-05, 2.5482978e-05,
    2.7139006e-05, 2.8902651e-05, 3.0780908e-05, 3.2781225e-05,
    3.4911534e-05, 3.7180282e-05, 3.9596466e-05, 4.2169667e-05,
    4.4910090e-05, 4.7828601e-05, 5.0936773e-05, 5.4246931e-05,
    5.7772202e-05, 6.1526565e-05, 6.5524908e-05, 6.9783085e-05,
    7.4317983e-05, 7.9147585e-05, 8.4291040e-05, 8.9768747e-05,
    9.5602426e-05, 1.0181521e-04, 1.0843174e-04, 1.1547824e-04,
    1.2298267e-04, 1.3097477e-04, 1.3948625e-04, 1.4855085e-04,
    1.5820453e-04, 1.6848555e-04, 1.7943469e-04, 1.9109536e-04,
    2.0351382e-04, 2.1673929e-04, 2.3082423e-04, 2.4582449e-04,
    2.6179955e-04, 2.7881276e-04, 2.9693158e-04, 3.1622787e-04,
    3.3677814e-04, 3.5866388e-04, 3.8197188e-04, 4.0679456e-04,
    4.3323036e-04, 4.6138411e-04, 4.9136745e-04, 5.2329927e-04,
    5.5730621e-04, 5.9352311e-04, 6.3209358e-04, 6.7317058e-04,
    7.1691700e-04, 7.6350630e-04, 8.1312324e-04, 8.6596457e-04,
    9.2223983e-04, 9.8217216e-04, 1.0459992e-03, 1.1139742e-03,
    1.1863665e-03, 1.2634633e-03, 1.3455702e-03, 1.4330129e-03,
    1.5261382e-03, 1.6253153e-03, 1.7309374e-03, 1.8434235e-03,
    1.9632195e-03, 2.0908006e-03, 2.2266726e-03, 2.3713743e-03,
    2.5254795e-03, 2.6895994e-03, 2.8643847e-03, 3.0505286e-03,
    3.2487691e-03, 3.4598925e-03, 3.6847358e-03, 3.9241906e-03,
    4.1792066e-03, 4.4507950e-03, 4.7400328e-03, 5.0480668e-03,
    5.3761186e-03, 5.7254891e-03, 6.0975636e-03, 6.4938176e-03,
    6.9158225e-03, 7.3652516e-03, 7.8438871e-03, 8.3536271e-03,
    8.8964928e-03, 9.4746370e-03, 1.0090352e-02, 1.0746080e-02,
    1.1444421e-02, 1.2188144e-02, 1.2980198e-02, 1.3823725e-02,
    1.4722068e-02, 1.5678791e-02, 1.6697687e-02, 1.7782797e-02,
    1.8938423e-02, 2.0169149e-02, 2.1479854e-02, 2.2875735e-02,
    2.4362330e-02, 2.5945531e-02, 2.7631618e-02, 2.9427276e-02,
    3.1339626e-02, 3.3376252e-02, 3.5545228e-02, 3.7855157e-02,
    4.0315199e-02, 4.2935108e-02, 4.5725273e-02, 4.8696758e-02,
    5.1861348e-02, 5.5231591e-02, 5.8820850e-02, 6.2643361e-02,
    6.6714279e-02, 7.1049749e-02, 7.5666962e-02, 8.0584227e-02,
    8.5821044e-02, 9.1398179e-02, 9.7337747e-02, 1.0366330e-01,
    1.1039993e-01, 1.1757434e-01, 1.2521498e-01, 1.3335215e-01,
    1.4201813e-01, 1.5124727e-01, 1.6107617e-01, 1.7154380e-01,
    1.8269168e-01, 1.9456402e-01, 2.0720788e-01, 2.2067342e-01,
    2.3501402e-01, 2.5028656e-01, 2.6655159e-01, 2.8387361e-01,
    3.0232132e-01, 3.2196786e-01, 3.4289114e-01, 3.6517414e-01,
    3.8890521e-01, 4.1417847e-01, 4.4109412e-01, 4.6975890e-01,
    5.0028648e-01, 5.3279791e-01, 5.6742212e-01, 6.0429640e-01,
    6.4356699e-01, 6.8538959e-01, 7.2993007e-01, 7.7736504e-01,
    8.2788260e-01, 8.8168307e-01, 9.3897980e-01, 1.0000000e+00,
)


class _BitWriter:
    def __init__(self):
        self.buf = bytearray()
        self.acc = 0
        self.bits = 0

    def write(self, value, count):
        if count <= 0:
            return
        self.acc |= (value & ((1 << count) - 1)) << self.bits
        self.bits += count
        while self.bits >= 8:
            self.buf.append(self.acc & 0xFF)
            self.acc >>= 8
            self.bits -= 8

    def finish(self):
        if self.bits > 0:
            self.buf.append(self.acc & 0xFF)
            self.acc = 0
            self.bits = 0
        return bytes(self.buf)


def _vorbis_float32_pack(val):
    if val == 0.0:
        return 0
    sign = 0x80000000 if val < 0 else 0
    val = abs(val)
    exp = int(math.floor(math.log(val, 2.0))) - 20
    mant = int(round(math.ldexp(val, -exp)))
    while mant >= (1 << 21):
        mant >>= 1
        exp += 1
    while mant < (1 << 20) and exp > -788:
        mant <<= 1
        exp -= 1
    return sign | ((exp + 788) << 21) | (mant & 0x1FFFFF)


def _vorbis_float32_unpack(packed):
    mant = packed & 0x1FFFFF
    if packed & 0x80000000:
        mant = -mant
    return math.ldexp(float(mant), ((packed & 0x7FE00000) >> 21) - 788)


def _ogg_crc(data):
    crc = 0
    for b in data:
        crc ^= b << 24
        for _ in range(8):
            crc = (((crc << 1) ^ 0x04C11DB7) if (crc & 0x80000000) else (crc << 1)) & 0xFFFFFFFF
    return crc


def _ogg_page(packets, header_type, granule, serial, seq):
    lacing = bytearray()
    body = bytearray()
    for pkt in packets:
        rem = len(pkt)
        while rem >= 255:
            lacing.append(255)
            rem -= 255
        lacing.append(rem)
        body.extend(pkt)
    header = bytearray(
        struct.pack("<4sBBqIIIB", b"OggS", 0, header_type, granule, serial, seq, 0, len(lacing))
    )
    page = header + lacing + body
    struct.pack_into("<I", page, 22, _ogg_crc(page))
    return bytes(page)


def encode_mono_ogg_vorbis(pcm_s16le, sample_rate=RATE, serial=0x43564552):
    """Pure-Python Vorbis I mono Ogg encoder (blocksize 256, Floor 1 + 8-bit residue)."""
    n = 256
    half = n // 2
    raw = array.array("h")
    raw.frombytes(pcm_s16le)
    num_samples = len(raw)
    samples = [s / 32768.0 for s in raw]

    win = [math.sin(0.5 * math.pi * (math.sin(math.pi * (i + 0.5) / n) ** 2)) for i in range(n)]
    mdct_cos = [
        [math.cos((2.0 * math.pi / n) * (idx + 0.5 + n / 4.0) * (k + 0.5)) for idx in range(n)]
        for k in range(half)
    ]

    id_hdr = struct.pack("<B6sIBIiiiBB", 1, b"vorbis", 0, 1, sample_rate, 0, 0, 0, 0x88, 1)
    vendor = b"Cultivera Vorbis I"
    cmt_hdr = (
        b"\x03vorbis" + struct.pack("<I", len(vendor)) + vendor + struct.pack("<I", 0) + b"\x01"
    )

    p_min = _vorbis_float32_pack(-2.0)
    p_delta = _vorbis_float32_pack(4.0 / 255.0)
    u_min = _vorbis_float32_unpack(p_min)
    u_delta = _vorbis_float32_unpack(p_delta)
    rev8 = [int(f"{i:08b}"[::-1], 2) for i in range(256)]

    sw = _BitWriter()
    sw.write(5, 8)
    for b in b"vorbis":
        sw.write(b, 8)
    sw.write(1, 8)  # 2 codebooks
    # Codebook 0: 1-bit classbook
    sw.write(0x564342, 24)
    sw.write(1, 16)
    sw.write(2, 24)
    sw.write(0, 1)
    sw.write(0, 1)
    sw.write(0, 5)
    sw.write(0, 5)
    sw.write(0, 4)
    # Codebook 1: 8-bit uniform scalar residue codebook
    sw.write(0x564342, 24)
    sw.write(1, 16)
    sw.write(256, 24)
    sw.write(1, 1)
    sw.write(7, 5)
    sw.write(256, 9)
    sw.write(1, 4)
    sw.write(p_min, 32)
    sw.write(p_delta, 32)
    sw.write(7, 4)
    sw.write(0, 1)
    for i in range(256):
        sw.write(i, 8)
    # Time transforms, Floor 1 (0 partitions, X=[0, 128]), Residue 1, Mapping 0, Mode 0
    sw.write(0, 6); sw.write(0, 16)
    sw.write(0, 6); sw.write(1, 16); sw.write(0, 5); sw.write(0, 2); sw.write(7, 4)
    sw.write(0, 6); sw.write(1, 16); sw.write(0, 24); sw.write(half, 24); sw.write(half - 1, 24)
    sw.write(0, 6); sw.write(0, 8); sw.write(1, 3); sw.write(0, 1); sw.write(1, 8)
    sw.write(0, 6); sw.write(0, 16); sw.write(0, 1); sw.write(0, 1); sw.write(0, 2)
    sw.write(0, 8); sw.write(0, 8); sw.write(0, 8)
    sw.write(0, 6); sw.write(0, 1); sw.write(0, 16); sw.write(0, 16); sw.write(0, 8)
    sw.write(1, 1)
    setup_hdr = sw.finish()

    padded = [0.0] * half + samples + [0.0] * (n + half)
    num_frames = (num_samples + half - 1) // half + 1
    packets = []
    scale = 4.0 / n
    for frame in range(num_frames):
        offset = frame * half
        block = [padded[offset + i] * win[i] for i in range(n)]
        coeffs = [scale * sum(block[i] * mdct_cos[k][i] for i in range(n)) for k in range(half)]
        peak = max((abs(c) for c in coeffs), default=0.0)
        bw = _BitWriter()
        bw.write(0, 1)
        if peak < 1e-7:
            bw.write(0, 1)
        else:
            target = peak / 1.98
            y_idx = 255
            for idx, val in enumerate(_FLOOR1_FROMDB):
                if val >= target:
                    y_idx = idx
                    break
            inv_floor = 1.0 / _FLOOR1_FROMDB[y_idx]
            bw.write(1, 1)
            bw.write(y_idx, 8)
            bw.write(y_idx, 8)
            bw.write(0, 1)
            for c in coeffs:
                q = int(round((c * inv_floor - u_min) / u_delta))
                bw.write(rev8[0 if q < 0 else (255 if q > 255 else q)], 8)
        packets.append(bw.finish())

    out = bytearray()
    seq = 0
    out.extend(_ogg_page([id_hdr], 0x02, 0, serial, seq)); seq += 1
    out.extend(_ogg_page([cmt_hdr, setup_hdr], 0x00, 0, serial, seq)); seq += 1
    produced = 0
    for i in range(0, len(packets), 16):
        chunk = packets[i : i + 16]
        is_last = i + 16 >= len(packets)
        for k in range(len(chunk)):
            if i + k > 0:
                produced += half
        granule = num_samples if is_last else min(num_samples, produced)
        out.extend(_ogg_page(chunk, 0x04 if is_last else 0x00, granule, serial, seq))
        seq += 1
    return bytes(out)


def _has_ffmpeg_libvorbis(ffmpeg_bin):
    if not shutil.which(ffmpeg_bin):
        return False
    try:
        res = subprocess.run(
            [ffmpeg_bin, "-hide_banner", "-encoders"],
            capture_output=True,
            text=True,
            check=False,
        )
        return res.returncode == 0 and "libvorbis" in res.stdout
    except OSError:
        return False


def main():
    if SOUNDS_DIR.exists():
        shutil.rmtree(SOUNDS_DIR)
    SOUNDS_DIR.mkdir(parents=True, exist_ok=True)
    ffmpeg_bin = os.environ.get("FFMPEG", "ffmpeg")
    use_ffmpeg = _has_ffmpeg_libvorbis(ffmpeg_bin)
    definitions = {}
    for event, rel in EVENTS.items():
        seed = int.from_bytes(hashlib.sha256(("cvera:" + event).encode()).digest()[:8], "little")
        rng = random.Random(seed)
        pcm = _to_pcm(SYNTH[event](rng))
        dest = SOUNDS_DIR / (rel + ".ogg")
        dest.parent.mkdir(parents=True, exist_ok=True)
        if use_ffmpeg:
            subprocess.run(
                [
                    ffmpeg_bin,
                    "-nostdin",
                    "-hide_banner",
                    "-loglevel",
                    "error",
                    "-y",
                    "-f",
                    "s16le",
                    "-ar",
                    str(RATE),
                    "-ac",
                    "1",
                    "-i",
                    "pipe:0",
                    "-fflags",
                    "+bitexact",
                    "-codec:a",
                    "libvorbis",
                    "-q:a",
                    "3",
                    str(dest),
                ],
                input=pcm,
                check=True,
            )
        else:
            serial = int.from_bytes(hashlib.sha256(event.encode()).digest()[:4], "little")
            dest.write_bytes(encode_mono_ogg_vorbis(pcm, RATE, serial=serial))
        definitions[event] = {
            "sounds": ["cvera:" + rel],
            "subtitle": "subtitles.cvera." + event,
        }
    for alias, rel in ALIASES.items():
        definitions[alias] = {
            "sounds": ["cvera:" + rel],
            "subtitle": "subtitles.cvera." + alias,
        }
    (ROOT / "sounds.json").write_text(
        json.dumps(definitions, indent=2, sort_keys=True) + "\n", encoding="utf8"
    )
    print(f"Generated {len(EVENTS)} Cultivera sounds ({'ffmpeg' if use_ffmpeg else 'pure-python vorbis'}).")


if __name__ == "__main__":
    main()
