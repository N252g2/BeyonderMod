"""Writes Beyonder's loot: what Tingen's chests and barrels hold, and what the mod adds to vanilla
structure chests (formulas and ingredients that fit the place).

Run from the repo root:  python3 tools/gen_loot.py
Creature drops and wild finds are in Java (server/BeyonderLoot); this is everything that is data.

Vanilla chests get extra loot through NeoForge's global loot modifiers: one `neoforge:add_table`
modifier per vanilla table, rolling our `inject/...` table on top of the vanilla one.
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data")

# vanilla table -> (formula weights by pathway, chance of a formula, {ingredient: chance})
INJECT = {
    "chests/simple_dungeon": ({"corpse_collector": 3, "warrior": 2, "prisoner": 2}, 0.25,
                              {"grave_frost": 0.15, "champion_sinew": 0.08}),
    "chests/abandoned_mineshaft": ({"assassin": 3, "prisoner": 2, "savant": 1}, 0.15,
                                   {"widow_venom": 0.12, "thinking_copper": 0.12}),
    "chests/stronghold_library": ({"reader": 3, "mystery_pryer": 3, "apprentice": 2}, 0.5,
                                  {"luminous_ink": 0.3, "starglass_splinter": 0.2}),
    "chests/stronghold_corridor": ({"apprentice": 3, "reader": 1}, 0.15, {"threshold_dust": 0.2}),
    "chests/stronghold_crossing": ({"apprentice": 3, "mystery_pryer": 1}, 0.15, {"threshold_dust": 0.2}),
    "chests/pillager_outpost": ({"marauder": 3, "criminal": 2}, 0.3, {"felons_blood": 0.2, "oathbound_wax": 0.1}),
    "chests/woodland_mansion": ({"secrets_suppliant": 3, "criminal": 2, "lawyer": 2, "reader": 1}, 0.35,
                                {"whisperwisp": 0.2, "oathbound_wax": 0.2}),
    "chests/ancient_city": ({"secrets_suppliant": 2, "mystery_pryer": 2, "corpse_collector": 2}, 0.3,
                            {"whisperwisp": 0.25, "grave_frost": 0.15}),
    "chests/desert_pyramid": ({"bard": 3, "savant": 2, "mystery_pryer": 1}, 0.3, {"noonbloom_petal": 0.3}),
    "chests/jungle_temple": ({"mystery_pryer": 2, "assassin": 2}, 0.3, {"widow_venom": 0.2}),
    "chests/shipwreck_supply": ({"sailor": 3}, 0.15, {"storm_pearl": 0.15}),
    "chests/shipwreck_treasure": ({"sailor": 2, "monster": 1}, 0.25, {"storm_pearl": 0.2}),
    "chests/shipwreck_map": ({"sailor": 1, "spectator": 1}, 0.15, {}),
    "chests/buried_treasure": ({"monster": 3, "sailor": 2}, 0.5, {"fortune_clover": 0.3}),
    "chests/underwater_ruin_small": ({"spectator": 2, "sailor": 1}, 0.15, {"unblinking_eye": 0.1}),
    "chests/underwater_ruin_big": ({"spectator": 3, "sailor": 1}, 0.25, {"unblinking_eye": 0.15}),
    "chests/ruined_portal": ({"monster": 2, "apprentice": 2}, 0.2, {"fortune_clover": 0.1}),
    "chests/igloo_chest": ({"apothecary": 2, "hunter": 2}, 0.4, {"moonpetal": 0.3, "quarry_heart": 0.2}),
    "chests/village/village_plains_house": ({"planter": 3, "lawyer": 2}, 0.12, {"living_seed": 0.12, "oathbound_wax": 0.05}),
    "chests/village/village_savanna_house": ({"planter": 3}, 0.1, {"living_seed": 0.12}),
    "chests/village/village_taiga_house": ({"hunter": 3, "planter": 1}, 0.12, {"quarry_heart": 0.1}),
    "chests/village/village_snowy_house": ({"hunter": 2, "corpse_collector": 1}, 0.12, {"grave_frost": 0.1}),
    "chests/village/village_desert_house": ({"bard": 2, "planter": 2}, 0.12, {"noonbloom_petal": 0.12}),
    "chests/village/village_temple": ({"apothecary": 2, "bard": 2, "secrets_suppliant": 1}, 0.2, {"moonpetal": 0.15}),
    "chests/village/village_weaponsmith": ({"warrior": 3}, 0.15, {"champion_sinew": 0.1}),
    "chests/village/village_cartographer": ({"lawyer": 1, "spectator": 1, "sailor": 1}, 0.15, {}),
    "chests/trial_chambers/reward": ({"arbiter": 3, "warrior": 2, "savant": 1}, 0.15, {"trial_wind": 0.2}),
    "chests/trial_chambers/supply": ({"arbiter": 1, "warrior": 1}, 0.08, {"trial_wind": 0.1}),
    "chests/trial_chambers/corridor": ({"arbiter": 2, "savant": 1}, 0.1, {"trial_wind": 0.1}),
    "gameplay/fishing": ({"monster": 1, "sailor": 1}, 0.01, {"fortune_clover": 0.01}),
}

# Tingen's own containers (the city builder gives some of its chests and barrels these tables)
TINGEN_HOME_FORMULAS = {"seer": 3, "reader": 4, "lawyer": 4, "marauder": 3, "sleepless": 3, "spectator": 2, "bard": 2,
                        "mystery_pryer": 2, "savant": 2, "apothecary": 2, "arbiter": 2, "criminal": 2}
TINGEN_PANTRY_FORMULAS = {"planter": 3, "sailor": 2, "apothecary": 2, "monster": 1, "warrior": 1, "hunter": 1}


def item(name, weight=1, count=None):
    e = {"type": "minecraft:item", "name": name if ":" in name else "beyonder:" + name, "weight": weight}
    if count and count != (1, 1):
        e["functions"] = [{"function": "minecraft:set_count",
                           "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}}]
    return e


def formula_pool(weights, chance):
    total = sum(weights.values())
    entries = [item(p + "_formula", w) for p, w in weights.items()]
    empty = round(total * (1 - chance) / chance)
    if empty > 0:
        entries.append({"type": "minecraft:empty", "weight": empty})
    return {"rolls": 1, "entries": entries}


def chance_pool(name, chance):
    return {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": chance}],
            "entries": [item(name)]}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def main():
    modifiers = []
    for table, (formulas, chance, extras) in INJECT.items():
        slug = table.replace("chests/", "").replace("/", "_")
        kind = "minecraft:fishing" if table.startswith("gameplay/fishing") else "minecraft:chest"
        pools = [formula_pool(formulas, chance)] + [chance_pool(n, c) for n, c in extras.items()]
        write(os.path.join(DATA, "beyonder", "loot_table", "inject", slug + ".json"),
              {"type": kind, "pools": pools, "random_sequence": "beyonder:inject/" + slug})
        write(os.path.join(DATA, "beyonder", "loot_modifiers", "inject_" + slug + ".json"), {
            "type": "neoforge:add_table",
            "conditions": [{"condition": "neoforge:loot_table_id", "loot_table_id": "minecraft:" + table}],
            "table": "beyonder:inject/" + slug,
        })
        modifiers.append("beyonder:inject_" + slug)
    write(os.path.join(DATA, "neoforge", "loot_modifiers", "global_loot_modifiers.json"),
          {"replace": False, "entries": modifiers})

    home = {"type": "minecraft:chest", "random_sequence": "beyonder:chests/tingen_home", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
            item("copper_penny", 20, (1, 6)), item("silver_soli", 6, (1, 2)), item("minecraft:paper", 10, (1, 4)),
            item("minecraft:book", 4), item("minecraft:candle", 4, (1, 2)), item("minecraft:bread", 6, (1, 3)),
            item("starlit_lavender", 3), item("dream_moss", 3), item("oathbound_wax", 2), item("luminous_ink", 1),
            item("revolver_round", 2, (1, 4)), item("midnight_dew", 1), item("minecraft:writable_book", 1),
        ]},
        formula_pool(TINGEN_HOME_FORMULAS, 0.1),
    ]}
    pantry = {"type": "minecraft:chest", "random_sequence": "beyonder:chests/tingen_pantry", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 3}, "entries": [
            item("minecraft:bread", 8, (1, 3)), item("minecraft:potato", 8, (1, 4)), item("minecraft:carrot", 6, (1, 4)),
            item("minecraft:coal", 8, (1, 4)), item("minecraft:wheat", 5, (1, 3)), item("minecraft:cod", 4, (1, 2)),
            item("minecraft:apple", 4, (1, 3)), item("minecraft:honey_bottle", 2), item("minecraft:dried_kelp", 3, (1, 4)),
            item("copper_penny", 6, (1, 3)), item("living_seed", 1), item("noonbloom_petal", 1),
        ]},
        formula_pool(TINGEN_PANTRY_FORMULAS, 0.04),
    ]}
    write(os.path.join(DATA, "beyonder", "loot_table", "chests", "tingen_home.json"), home)
    write(os.path.join(DATA, "beyonder", "loot_table", "chests", "tingen_pantry.json"), pantry)
    print(f"loot written: {len(modifiers)} vanilla tables injected, 2 Tingen tables")


if __name__ == "__main__":
    main()
