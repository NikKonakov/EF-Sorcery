#!/usr/bin/env python3
"""Writes the empty 3x3x3 structure that the GameTests run in.

Every GameTest needs a structure file: the game builds it in the test world
and runs the test inside. The mod's tests only need room to stand in, so this
structure is a 3x3x3 cube of air. Normally a structure is saved from a
structure block in game; this script writes the same file directly, so the
binary file in the repository can be rebuilt and explained.

Output: src/main/resources/data/epicfight_sorcery/structure/empty.nbt
Run it again only if the file is lost:  python3 tools/ci/make_empty_structure.py
"""
import gzip
import struct
from pathlib import Path

# Minecraft's NBT format: every value starts with a one-byte type.
INT, STRING, LIST, COMPOUND, END = 3, 8, 9, 10, 0
# The "data version" of Minecraft 1.21.1. It tells the game that the file needs no upgrade.
DATA_VERSION_1_21_1 = 3955
SIZE = 3


def name(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def int_tag(key, value):
    return bytes([INT]) + name(key) + struct.pack(">i", value)


def int_list(key, values):
    return bytes([LIST]) + name(key) + bytes([INT]) + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values)


def compound_list(key, compounds):
    kind = COMPOUND if compounds else END
    return bytes([LIST]) + name(key) + bytes([kind]) + struct.pack(">i", len(compounds)) + b"".join(c + bytes([END]) for c in compounds)


def main():
    air = bytes([STRING]) + name("Name") + name("minecraft:air")
    blocks = [int_list("pos", [x, y, z]) + int_tag("state", 0) for x in range(SIZE) for y in range(SIZE) for z in range(SIZE)]
    root = (bytes([COMPOUND]) + name("")
            + int_tag("DataVersion", DATA_VERSION_1_21_1)
            + int_list("size", [SIZE, SIZE, SIZE])
            + compound_list("palette", [air])
            + compound_list("blocks", blocks)
            + compound_list("entities", [])
            + bytes([END]))
    target = Path(__file__).resolve().parents[2] / "src/main/resources/data/epicfight_sorcery/structure/empty.nbt"
    target.parent.mkdir(parents=True, exist_ok=True)
    # mtime=0 keeps the file byte-for-byte the same on every run.
    target.write_bytes(gzip.compress(root, mtime=0))
    print("wrote %s (%d bytes)" % (target, target.stat().st_size))


if __name__ == "__main__":
    main()
