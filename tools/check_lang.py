"""Checks that every translation key the mod uses has an English line in en_us.json.

Run from the repo root:  python3 tools/check_lang.py
Exits non-zero (and lists the keys) if any are missing. CI runs it before building.

Keys come from three places:
  * string literals in the Java sources that look like Beyonder keys
    (message.beyonder.x, tooltip.beyonder.x, screen.beyonder.x and so on);
  * keys the code builds from ids: abilities (ability.beyonder.<id>), Sequence names
    (pathway.beyonder.<pathway>.<n>), acting hints for implemented Sequences, enum labels
    (slots, appearance, backgrounds), compass points and distances;
  * every registered block and item (block.beyonder.x / item.beyonder.x).
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
JAVA = os.path.join(ROOT, "src", "main", "java")
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "beyonder", "lang", "en_us.json")

PREFIXES = ("message", "tooltip", "screen", "hud", "command", "ability", "pathway", "acting", "quality",
            "slot", "appearance", "background", "vision", "marker", "direction", "distance", "key", "townsfolk", "hint", "tarot", "dream")


def java_sources():
    out = {}
    for path in glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True):
        with open(path, encoding="utf-8") as f:
            out[os.path.relpath(path, ROOT)] = f.read()
    return out


def literal_keys(src):
    pattern = re.compile(r'"((?:%s)\.beyonder\.[a-z0-9_.]*[a-z0-9_])"' % "|".join(PREFIXES))
    keys = set()
    for text in src.values():
        for k in pattern.findall(text):
            if not k.endswith("."):
                keys.add(k)
    return keys


def built_keys(src):
    keys = set()
    every = "\n".join(src.values())
    # abilities: super("card_throw", Pathway.SEER, 8, ...)
    for ability in re.findall(r'super\("([a-z0-9_]+)",\s*Pathway\.[A-Z_]+,\s*\d', every):
        keys.add(f"ability.beyonder.{ability}")
    # pathways: NAME("id", colour, List.of(names...), lowestImplemented, spiritVisionFrom)
    pathway_src = src[os.path.join("src", "main", "java", "io", "github", "n252g2", "beyonder", "core", "Pathway.java")]
    for pid, names, lowest in re.findall(r'[A-Z_]+\("([a-z_]+)",\s*0x[0-9A-Fa-f]+,\s*List\.of\(([^)]*)\),\s*(\d+|Pathway\.MORTAL)',
                                         pathway_src, re.S):
        count = len(re.findall(r'"[^"]+"', names))
        for i in range(count):
            keys.add(f"pathway.beyonder.{pid}.{9 - i}")
        if lowest.isdigit():
            for seq in range(int(lowest), 10):
                keys.add(f"acting.beyonder.{pid}.{seq}")
    keys.add("pathway.beyonder.mortal")
    # tarot cards by arcana id (Divination.ARCANA) and dream places ("dream.beyonder.place." + key)
    m = re.search(r'ARCANA\s*=\s*\{([^}]*)\}', every)
    if m:
        for card in re.findall(r'"([a-z_]+)"', m.group(1)):
            keys.add(f"tarot.beyonder.card.{card}")
    for gift in re.findall(r'new Gift\(\d+,\s*MobEffects\.[A-Z_]+,\s*[0-9.]+F,\s*"([a-z_]+)"\)', every):
        keys.add(f"tarot.beyonder.gift.{gift}")
    for place in re.findall(r'new Place\(StructureTags\.[A-Z_]+,\s*"([a-z_]+)"\)', every):
        keys.add(f"dream.beyonder.place.{place}")
    # townsfolk: what a passer-by says when stopped (static final int DAY_LINES = 16, NIGHT_LINES = 8;)
    m = re.search(r'DAY_LINES\s*=\s*(\d+),\s*NIGHT_LINES\s*=\s*(\d+)', every)
    if m:
        for i in range(int(m.group(1))):
            keys.add(f"townsfolk.beyonder.day.{i}")
        for i in range(int(m.group(2))):
            keys.add(f"townsfolk.beyonder.night.{i}")
    for q in ("rough", "ordinary", "fine", "perfect"):
        keys.add(f"quality.beyonder.{q}")
    for d in ("east", "south_east", "south", "south_west", "west", "north_west", "north", "north_east"):
        keys.add(f"direction.beyonder.{d}")
    for d in ("very_close", "nearby", "some_way", "far"):
        keys.add(f"distance.beyonder.{d}")
    for phase in range(1, 5):
        keys.add(f"command.beyonder.city.phase.{phase}")
    # words some powers build from a family and a returned name (SpectatorPathway.mood, ReaderPathway.weakness...)
    for family, method in (("mood", "mood"), ("health", "health"), ("weak", "weakness")):
        for path, text in src.items():
            m = re.search(r"public static String %s\(.*?\n    }" % method, text, re.S)
            if m:
                for word in re.findall(r'"([a-z_]+)"', m.group(0)):
                    keys.add(f"message.beyonder.{family}.{word}")
    return keys


def registered_keys(src):
    keys = set()
    every = "\n".join(src.values())
    for name in re.findall(r'register(?:Item|SimpleBlockItem)\("([a-z0-9_]+)"', every):
        keys.add(("item", name))
    for name in re.findall(r'register(?:Block|SimpleBlock)\("([a-z0-9_]+)"', every):
        keys.add(("block", name))
    for name in re.findall(r'(?:ingredient|formula|clothing|potion)\("([a-z0-9_]+)"', every):
        keys.add(("item", name))
    return keys


def lore_keys(src):
    """Ingredients are LoreItems: each needs a line of lore (item.beyonder.<name>.desc) too."""
    every = "\n".join(src.values())
    return {f"item.beyonder.{name}.desc" for name in re.findall(r'ingredient\("([a-z0-9_]+)"', every)}


def main():
    src = java_sources()
    lang = json.load(open(LANG, encoding="utf-8"))
    wanted = literal_keys(src) | built_keys(src) | lore_keys(src)
    missing = sorted(k for k in wanted if k not in lang)
    for kind, name in sorted(registered_keys(src)):
        if f"item.beyonder.{name}" not in lang and f"block.beyonder.{name}" not in lang:
            missing.append(f"{kind}.beyonder.{name}")
    empty = sorted(k for k, v in lang.items() if not str(v).strip())
    if missing or empty:
        for k in missing:
            print("missing:", k)
        for k in empty:
            print("empty:", k)
        sys.exit(1)
    print(f"lang ok: {len(wanted)} keys used in code, {len(lang)} lines in en_us.json")


if __name__ == "__main__":
    main()
