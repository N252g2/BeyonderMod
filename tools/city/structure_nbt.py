"""Writes Minecraft structure files (.nbt, gzipped) from a city building volume.

Only what structures need: a palette of block states, the blocks (with sign text as block-entity NBT)
and their size. Positions with no block are left as they are when the structure is placed.
"""
import gzip
import io
import json
import struct

DATA_VERSION = 3955  # Minecraft 1.21.1

END, BYTE, INT, STRING, LIST, COMPOUND = 0, 1, 3, 8, 9, 10


def _str(s):
    data = s.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def _tag(tag_type, name, payload):
    return bytes([tag_type]) + _str(name) + payload


def _int(v):
    return struct.pack(">i", v)


def _byte(v):
    return struct.pack(">b", v)


def _list(elem_type, items):
    return bytes([elem_type]) + struct.pack(">i", len(items)) + b"".join(items)


def _compound(entries):
    return b"".join(entries) + b"\x00"


def _sign_side(lines, colour="black", glowing=False):
    messages = [_str(json.dumps({"text": line})) for line in (list(lines) + ["", "", "", ""])[:4]]
    return _compound([
        _tag(LIST, "messages", _list(STRING, messages)),
        _tag(STRING, "color", _str(colour)),
        _tag(BYTE, "has_glowing_text", _byte(1 if glowing else 0)),
    ])


def sign_nbt(state_name, lines):
    kind = "minecraft:hanging_sign" if "hanging_sign" in state_name else "minecraft:sign"
    return _compound([
        _tag(STRING, "id", _str(kind)),
        _tag(COMPOUND, "front_text", _sign_side(lines)),
        _tag(COMPOUND, "back_text", _sign_side([])),
        _tag(BYTE, "is_waxed", _byte(1)),
    ])


def write(size, blocks, path):
    """size (sx, sy, sz); blocks: list of (x, y, z, (name, props), nbt-or-None). Writes gzipped NBT."""
    palette, index, entries = [], {}, []
    for x, y, z, (name, props), nbt in blocks:
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            palette.append((name, props))
        fields = [_tag(LIST, "pos", _list(INT, [_int(x), _int(y), _int(z)])), _tag(INT, "state", _int(index[key]))]
        if nbt is not None:
            fields.append(_tag(COMPOUND, "nbt", nbt))
        entries.append(_compound(fields))
    pal = []
    for name, props in palette:
        fields = [_tag(STRING, "Name", _str(name))]
        if props:
            fields.append(_tag(COMPOUND, "Properties",
                               _compound([_tag(STRING, k, _str(str(v))) for k, v in sorted(props.items())])))
        pal.append(_compound(fields))
    root = _compound([
        _tag(INT, "DataVersion", _int(DATA_VERSION)),
        _tag(LIST, "size", _list(INT, [_int(size[0]), _int(size[1]), _int(size[2])])),
        _tag(LIST, "palette", _list(COMPOUND, pal)),
        _tag(LIST, "blocks", _list(COMPOUND, entries)),
        _tag(LIST, "entities", _list(COMPOUND, [])),
    ])
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
        gz.write(_tag(COMPOUND, "", root))
    with open(path, "wb") as f:
        f.write(buf.getvalue())
