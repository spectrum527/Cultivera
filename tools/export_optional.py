"""Read an offline world copy and list optional inventory references without loading any mods."""

import argparse
import csv
import re
import struct
import sys
import zlib
from pathlib import Path

LIMIT = 32 * 1024 * 1024
SOURCE = re.compile(r"^(farmersdelight|kaleidoscope_cookery|kaleidoscope_tavern):[a-z0-9_./-]+$")
SAVED = re.compile(
    r"^cvera:(?:(?:can|juice|sauce|bottle/(?:juice|sauce))/(farmersdelight|kaleidoscope_cookery|kaleidoscope_tavern)/[a-z0-9_./-]+|(?:bottle/)?wine/(tea_rice_wine|ice_wine)(?:/[a-z_]+)?)$"
)
SCALARS = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}


def origin(value):
    match = SOURCE.fullmatch(value)
    if match:
        return match[1]
    match = SAVED.fullmatch(value)
    if match:
        return match[1] or (
            "kaleidoscope_cookery" if match[2] == "tea_rice_wine" else "kaleidoscope_tavern"
        )
    if value in ("cvera:porridge/rice", "cvera:bowl/rice_porridge") or value.startswith(
        ("cvera:wine/rice_wine/", "cvera:bottle/wine/rice_wine/")
    ):
        return "farmersdelight"
    if value == "ecera:culture_medium":
        return "ecera"
    return None


class NBT:
    """Read standard big-endian Java saves. Primitive arrays need no item inspection."""

    def __init__(self, raw):
        self.data = memoryview(raw)
        self.offset = 0

    def take(self, count):
        start = self.offset
        self.offset += count
        if count < 0 or self.offset > len(self.data):
            raise ValueError("truncated NBT")
        return self.data[start : self.offset]

    def number(self, fmt):
        return struct.unpack(fmt, self.take(struct.calcsize(fmt)))[0]

    def string(self):
        return bytes(self.take(self.number(">H"))).decode("utf-8", errors="replace")

    def value(self, kind, depth):
        if depth > 64:
            raise ValueError("nested NBT exceeds depth limit")
        if kind in SCALARS:
            return self.number(SCALARS[kind])
        if kind in (7, 11, 12):
            self.take(self.number(">i") * {7: 1, 11: 4, 12: 8}[kind])
            return None
        if kind == 8:
            return self.string()
        if kind == 9:
            element = self.number(">B")
            length = self.number(">i")
            if not 0 <= length <= 1_000_000:
                raise ValueError("invalid NBT list length")
            return [self.value(element, depth + 1) for _ in range(length)]
        if kind == 10:
            result = {}
            while True:
                item = self.number(">B")
                if item == 0:
                    return result
                field = self.string()
                result[field] = self.value(item, depth + 1)
        raise ValueError("unknown NBT type")

    def root(self):
        if self.number(">B") != 10:
            raise ValueError("expected a compound root")
        self.string()
        return self.value(10, 0)


def decompress(data, codec):
    if codec == 3:
        if len(data) > LIMIT:
            raise ValueError("raw chunk too large")
        return data
    if codec not in (1, 2):
        raise ValueError(f"unsupported region compression type {codec}")
    reader = zlib.decompressobj(31 if codec == 1 else 15)
    raw = reader.decompress(data, LIMIT + 1)
    if len(raw) > LIMIT or not reader.eof:
        raise ValueError("large or incomplete chunk")
    return raw


def chunks(file):
    rx, rz = map(int, file.stem.split(".")[1:])
    with file.open("rb") as stream:
        header = stream.read(4096)
        if not header:  # Newly allocated entity regions may contain no chunks.
            return
        if len(header) != 4096:
            raise ValueError("truncated region header")
        for index, (entry,) in enumerate(struct.iter_unpack(">I", header)):
            if not entry:
                continue
            stream.seek((entry >> 8) * 4096)
            size, codec = struct.unpack(">IB", stream.read(5))
            if size < 1 or size > (entry & 255) * 4096 - 4:
                raise ValueError("invalid chunk length")
            x, z = rx * 32 + index % 32, rz * 32 + index // 32
            if codec & 128:
                external = file.with_name(f"c.{x}.{z}.mcc")
                if external.is_symlink() or external.stat().st_size > LIMIT:
                    raise ValueError("invalid external chunk")
                packed = external.read_bytes()
            else:
                packed = stream.read(size - 1)
            yield f"{x},{z}", decompress(packed, codec & 127)


def inspect(node, path="", pos=""):
    if isinstance(node, list):
        for index, entry in enumerate(node):
            yield from inspect(entry, f"{path}[{index}]", pos)
    if not isinstance(node, dict):
        return
    if all(key in node for key in ("x", "y", "z")):
        pos = ",".join(str(node[key]) for key in ("x", "y", "z"))
    for key, value in node.items():
        location = f"{path}.{key}" if path else key
        if isinstance(value, (list, dict)):
            yield from inspect(value, location, pos)
            continue
        if not isinstance(value, str):
            continue
        mod = origin(value)
        if not mod:
            continue
        quantity, kind = "", "reference"
        if key == "id" and ("Count" in node or "count" in node):
            quantity, kind = node.get("Count", node.get("count")), "item"
        if key.startswith("fluid") or key in ("FluidName", "Fluid"):
            suffix = key[5:] if key.startswith("fluid") else ""
            quantity = node.get("amount" + suffix, node.get("Amount", ""))
            kind = "mB" if quantity != "" else "reference"
        if ".signature." in location:
            kind = "recipe snapshot"
        if key == "Name" and ".palette" in location:
            kind = "chunk palette"
        yield pos, location, mod, value, quantity, kind


def entries(file):
    if file.suffix == ".mca":
        yield from chunks(file)
    else:
        if file.stat().st_size > LIMIT:
            raise ValueError("compressed file too large")
        yield "", decompress(file.read_bytes(), 1)


def export(world, output):
    if not (world / "level.dat").is_file():
        raise ValueError("expected a world copy with level.dat")
    if output.is_relative_to(world):
        raise ValueError("write the report outside the world directory")
    files = [world / "level.dat", *(world / "playerdata").glob("*.dat")]
    files.extend(
        path for path in world.rglob("r.*.mca") if path.parent.name in ("region", "entities")
    )
    files.extend(path for path in world.rglob("*.dat") if path.parent.name == "data")
    errors = 0
    hits = 0
    with output.open("x", encoding="utf-8-sig", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["file", "chunk", "position", "field", "module", "id", "quantity", "kind"])
        for file in sorted(set(files)):
            try:
                if not file.resolve().is_relative_to(world) or file.is_symlink():
                    raise ValueError("refusing linked input")
                for chunk, raw in entries(file):
                    if not any(
                        word in raw
                        for word in (
                            b"kaleidoscope_",
                            b"farmersdelight",
                            b"rice_wine",
                            b"rice_porridge",
                            b"porridge/rice",
                            b"ice_wine",
                            b"ecera:culture_medium",
                        )
                    ):
                        continue
                    root = NBT(raw).root()
                    if file == world / "level.dat":
                        root = root.get("Data", {}).get("Player", {})
                    for record in inspect(root):
                        row = [str(file.relative_to(world)), chunk, *record]
                        # Prevent arbitrary modded NBT field names from becoming spreadsheet formulas.
                        writer.writerow(
                            [
                                "'" + x
                                if isinstance(x, str)
                                and x.startswith(("=", "+", "-", "@", "\t", "\r"))
                                else x
                                for x in row
                            ]
                        )
                        hits += 1
            except (ValueError, OSError, zlib.error, struct.error) as error:
                print(f"Incomplete scan of {file}: {error}", file=sys.stderr)
                errors += 1
    print(f"{hits} references in {len(files)} files, {errors} incomplete files. Report: {output}")
    return 1 if errors else 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world_copy", type=Path)
    parser.add_argument("report_csv", type=Path)
    args = parser.parse_args()
    sys.exit(export(args.world_copy.resolve(), args.report_csv.resolve()))
