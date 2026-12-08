package io.github.n252g2.beyonder.brewing;

import io.github.n252g2.beyonder.content.BeyonderItems;
import io.github.n252g2.beyonder.core.Pathway;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * A potion formula: what goes into the flask at an Apothecary Bench. Every formula also needs one
 * water bottle as its base. Ingredients are suppliers so this enum can be loaded before the items
 * are registered; plain Minecraft items can be ingredients too. New formulas go at the end (the
 * brewing screen refers to them by position).
 */
public enum Formula {
    SEER(Pathway.SEER, 9, 0x6C7FD6, () -> BeyonderItems.SEER_POTION.get(), ingredients(
            BeyonderItems.STARLIT_LAVENDER, 1,
            BeyonderItems.DREAM_MOSS, 2,
            BeyonderItems.WRAITH_ASH, 1)),
    CLOWN(Pathway.SEER, 8, 0xC8403F, () -> BeyonderItems.CLOWN_POTION.get(), ingredients(
            BeyonderItems.SHADOW_SILK, 2,
            BeyonderItems.PHANTOM_EYE, 1,
            BeyonderItems.WRAITH_ASH, 1,
            BeyonderItems.STARLIT_LAVENDER, 1)),
    MAGICIAN(Pathway.SEER, 7, 0x9B5FD0, () -> BeyonderItems.MAGICIAN_POTION.get(), ingredients(
            BeyonderItems.MIRROR_SHARD, 2,
            BeyonderItems.PHANTOM_EYE, 1,
            BeyonderItems.CRIMSON_SPORE, 1,
            BeyonderItems.DREAM_MOSS, 1)),
    APPRENTICE(Pathway.APPRENTICE, 9, 0x6FE0E8, () -> BeyonderItems.APPRENTICE_POTION.get(), ingredients(
            BeyonderItems.THRESHOLD_DUST, 1,
            BeyonderItems.STARLIT_LAVENDER, 1,
            BeyonderItems.DREAM_MOSS, 1)),
    MARAUDER(Pathway.MARAUDER, 9, 0xA59BC2, () -> BeyonderItems.MARAUDER_POTION.get(), ingredients(
            BeyonderItems.GLIMMER_MITE, 1,
            BeyonderItems.SHADOW_SILK, 1,
            BeyonderItems.WRAITH_ASH, 1)),
    SPECTATOR(Pathway.SPECTATOR, 9, 0xE58FD0, () -> BeyonderItems.SPECTATOR_POTION.get(), ingredients(
            BeyonderItems.UNBLINKING_EYE, 1,
            BeyonderItems.DREAM_MOSS, 2)),
    BARD(Pathway.BARD, 9, 0xFFD24A, () -> BeyonderItems.BARD_POTION.get(), ingredients(
            BeyonderItems.NOONBLOOM_PETAL, 2,
            (Supplier<Item>) () -> Items.HONEYCOMB, 1)),
    SAILOR(Pathway.SAILOR, 9, 0x2F7FC8, () -> BeyonderItems.SAILOR_POTION.get(), ingredients(
            BeyonderItems.STORM_PEARL, 1,
            (Supplier<Item>) () -> Items.KELP, 2,
            BeyonderItems.WRAITH_ASH, 1)),
    READER(Pathway.READER, 9, 0xEDE8D6, () -> BeyonderItems.READER_POTION.get(), ingredients(
            BeyonderItems.LUMINOUS_INK, 1,
            (Supplier<Item>) () -> Items.PAPER, 2,
            BeyonderItems.DREAM_MOSS, 1)),
    SECRETS_SUPPLIANT(Pathway.SECRETS_SUPPLIANT, 9, 0xA2445E, () -> BeyonderItems.SECRETS_SUPPLIANT_POTION.get(), ingredients(
            BeyonderItems.WHISPERWISP, 1,
            BeyonderItems.SHADOW_SILK, 1,
            (Supplier<Item>) () -> Items.CANDLE, 1)),
    SLEEPLESS(Pathway.SLEEPLESS, 9, 0x5A5FC8, () -> BeyonderItems.SLEEPLESS_POTION.get(), ingredients(
            BeyonderItems.MIDNIGHT_DEW, 2,
            BeyonderItems.PHANTOM_EYE, 1)),
    CORPSE_COLLECTOR(Pathway.CORPSE_COLLECTOR, 9, 0xB4C7C2, () -> BeyonderItems.CORPSE_COLLECTOR_POTION.get(), ingredients(
            BeyonderItems.GRAVE_FROST, 1,
            BeyonderItems.WRAITH_ASH, 2,
            (Supplier<Item>) () -> Items.BONE, 1)),
    WARRIOR(Pathway.WARRIOR, 9, 0xD98E3F, () -> BeyonderItems.WARRIOR_POTION.get(), ingredients(
            BeyonderItems.CHAMPION_SINEW, 1,
            (Supplier<Item>) () -> Items.IRON_NUGGET, 2)),
    ASSASSIN(Pathway.ASSASSIN, 9, 0xC44FA0, () -> BeyonderItems.ASSASSIN_POTION.get(), ingredients(
            BeyonderItems.WIDOW_VENOM, 1,
            BeyonderItems.SHADOW_SILK, 1,
            (Supplier<Item>) () -> Items.SPIDER_EYE, 1)),
    HUNTER(Pathway.HUNTER, 9, 0xE5532E, () -> BeyonderItems.HUNTER_POTION.get(), ingredients(
            BeyonderItems.QUARRY_HEART, 1,
            (Supplier<Item>) () -> Items.LEATHER, 1,
            (Supplier<Item>) () -> Items.FEATHER, 2)),
    MYSTERY_PRYER(Pathway.MYSTERY_PRYER, 9, 0x9468D6, () -> BeyonderItems.MYSTERY_PRYER_POTION.get(), ingredients(
            BeyonderItems.STARGLASS_SPLINTER, 1,
            BeyonderItems.STARLIT_LAVENDER, 1,
            (Supplier<Item>) () -> Items.GLOWSTONE_DUST, 1)),
    SAVANT(Pathway.SAVANT, 9, 0x4CB8A0, () -> BeyonderItems.SAVANT_POTION.get(), ingredients(
            BeyonderItems.THINKING_COPPER, 1,
            (Supplier<Item>) () -> Items.REDSTONE, 2,
            (Supplier<Item>) () -> Items.PAPER, 1)),
    MONSTER(Pathway.MONSTER, 9, 0x9BD64C, () -> BeyonderItems.MONSTER_POTION.get(), ingredients(
            BeyonderItems.FORTUNE_CLOVER, 1,
            (Supplier<Item>) () -> Items.RABBIT_FOOT, 1,
            (Supplier<Item>) () -> Items.GOLD_NUGGET, 2)),
    PLANTER(Pathway.PLANTER, 9, 0x4FA846, () -> BeyonderItems.PLANTER_POTION.get(), ingredients(
            BeyonderItems.LIVING_SEED, 1,
            (Supplier<Item>) () -> Items.BONE_MEAL, 2,
            BeyonderItems.DREAM_MOSS, 1)),
    APOTHECARY(Pathway.APOTHECARY, 9, 0xE07A9A, () -> BeyonderItems.APOTHECARY_POTION.get(), ingredients(
            BeyonderItems.MOONPETAL, 2,
            (Supplier<Item>) () -> Items.GLISTERING_MELON_SLICE, 1)),
    CRIMINAL(Pathway.CRIMINAL, 9, 0xB3262E, () -> BeyonderItems.CRIMINAL_POTION.get(), ingredients(
            BeyonderItems.FELONS_BLOOD, 1,
            BeyonderItems.WRAITH_ASH, 1,
            (Supplier<Item>) () -> Items.GUNPOWDER, 1)),
    PRISONER(Pathway.PRISONER, 9, 0xA86A4A, () -> BeyonderItems.PRISONER_POTION.get(), ingredients(
            BeyonderItems.RUSTED_SHACKLE, 1,
            (Supplier<Item>) () -> Items.CHAIN, 1,
            (Supplier<Item>) () -> Items.ROTTEN_FLESH, 2)),
    LAWYER(Pathway.LAWYER, 9, 0xB8A26A, () -> BeyonderItems.LAWYER_POTION.get(), ingredients(
            BeyonderItems.OATHBOUND_WAX, 1,
            (Supplier<Item>) () -> Items.PAPER, 1,
            (Supplier<Item>) () -> Items.GOLD_NUGGET, 1)),
    ARBITER(Pathway.ARBITER, 9, 0x5FB0E8, () -> BeyonderItems.ARBITER_POTION.get(), ingredients(
            BeyonderItems.TRIAL_WIND, 1,
            (Supplier<Item>) () -> Items.IRON_NUGGET, 1,
            BeyonderItems.STARLIT_LAVENDER, 1)),
    // Sequence 8 of the other pathways (appended: formulas are saved by their place in this list)
    TRICKMASTER(Pathway.APPRENTICE, 8, 0x3FB8C8, () -> BeyonderItems.TRICKMASTER_POTION.get(), ingredients(
            BeyonderItems.TRICKSTER_EMBER, 1,
            BeyonderItems.THRESHOLD_DUST, 1,
            (Supplier<Item>) () -> Items.GLOWSTONE_DUST, 1,
            BeyonderItems.DREAM_MOSS, 1)),
    SWINDLER(Pathway.MARAUDER, 8, 0x8A7FB0, () -> BeyonderItems.SWINDLER_POTION.get(), ingredients(
            BeyonderItems.GILDED_TONGUE, 1,
            BeyonderItems.GLIMMER_MITE, 1,
            (Supplier<Item>) () -> Items.GOLD_NUGGET, 2,
            BeyonderItems.SHADOW_SILK, 1)),
    TELEPATHIST(Pathway.SPECTATOR, 8, 0xC86AB4, () -> BeyonderItems.TELEPATHIST_POTION.get(), ingredients(
            BeyonderItems.ECHOING_TEAR, 1,
            BeyonderItems.UNBLINKING_EYE, 1,
            (Supplier<Item>) () -> Items.AMETHYST_SHARD, 1,
            BeyonderItems.DREAM_MOSS, 1)),
    LIGHT_SUPPLIANT(Pathway.BARD, 8, 0xF0C030, () -> BeyonderItems.LIGHT_SUPPLIANT_POTION.get(), ingredients(
            BeyonderItems.DAWN_BLOOM, 2,
            BeyonderItems.NOONBLOOM_PETAL, 1,
            (Supplier<Item>) () -> Items.GLOWSTONE_DUST, 1,
            (Supplier<Item>) () -> Items.HONEYCOMB, 1)),
    FOLK_OF_RAGE(Pathway.SAILOR, 8, 0x2A64B0, () -> BeyonderItems.FOLK_OF_RAGE_POTION.get(), ingredients(
            BeyonderItems.RAGE_SPINE, 1,
            BeyonderItems.STORM_PEARL, 1,
            (Supplier<Item>) () -> Items.PRISMARINE_SHARD, 1,
            (Supplier<Item>) () -> Items.BLAZE_POWDER, 1)),
    STUDENT_OF_RATIOCINATION(Pathway.READER, 8, 0xD8D0B8, () -> BeyonderItems.STUDENT_OF_RATIOCINATION_POTION.get(), ingredients(
            BeyonderItems.REASONING_LENS, 1,
            BeyonderItems.LUMINOUS_INK, 1,
            (Supplier<Item>) () -> Items.BOOK, 1,
            BeyonderItems.STARLIT_LAVENDER, 1)),
    LISTENER(Pathway.SECRETS_SUPPLIANT, 8, 0x8A3450, () -> BeyonderItems.LISTENER_POTION.get(), ingredients(
            BeyonderItems.LISTENING_SHELL, 1,
            BeyonderItems.WHISPERWISP, 1,
            (Supplier<Item>) () -> Items.SCULK, 1,
            BeyonderItems.WRAITH_ASH, 1)),
    MIDNIGHT_POET(Pathway.SLEEPLESS, 8, 0x4A4FB0, () -> BeyonderItems.MIDNIGHT_POET_POTION.get(), ingredients(
            BeyonderItems.NOCTURNE_QUILL, 1,
            BeyonderItems.MIDNIGHT_DEW, 2,
            (Supplier<Item>) () -> Items.INK_SAC, 1,
            (Supplier<Item>) () -> Items.PHANTOM_MEMBRANE, 1)),
    GRAVEDIGGER(Pathway.CORPSE_COLLECTOR, 8, 0x98ACA6, () -> BeyonderItems.GRAVEDIGGER_POTION.get(), ingredients(
            BeyonderItems.RESTLESS_EARTH, 2,
            BeyonderItems.GRAVE_FROST, 1,
            (Supplier<Item>) () -> Items.BONE, 2,
            BeyonderItems.WRAITH_ASH, 1)),
    PUGILIST(Pathway.WARRIOR, 8, 0xC07830, () -> BeyonderItems.PUGILIST_POTION.get(), ingredients(
            BeyonderItems.BRAWLERS_KNUCKLE, 1,
            BeyonderItems.CHAMPION_SINEW, 1,
            (Supplier<Item>) () -> Items.IRON_INGOT, 1,
            (Supplier<Item>) () -> Items.LEATHER, 1)),
    INSTIGATOR(Pathway.ASSASSIN, 8, 0xA83E88, () -> BeyonderItems.INSTIGATOR_POTION.get(), ingredients(
            BeyonderItems.RANCOR_GLAND, 1,
            BeyonderItems.WIDOW_VENOM, 1,
            (Supplier<Item>) () -> Items.SPIDER_EYE, 1,
            BeyonderItems.SHADOW_SILK, 1)),
    PROVOKER(Pathway.HUNTER, 8, 0xC84422, () -> BeyonderItems.PROVOKER_POTION.get(), ingredients(
            BeyonderItems.GOADING_HORN, 1,
            BeyonderItems.QUARRY_HEART, 1,
            (Supplier<Item>) () -> Items.BLAZE_POWDER, 1,
            (Supplier<Item>) () -> Items.FLINT, 1)),
    MELEE_SCHOLAR(Pathway.MYSTERY_PRYER, 8, 0x7A54B8, () -> BeyonderItems.MELEE_SCHOLAR_POTION.get(), ingredients(
            BeyonderItems.TEMPERED_BONE, 1,
            BeyonderItems.STARGLASS_SPLINTER, 1,
            (Supplier<Item>) () -> Items.BOOK, 1,
            (Supplier<Item>) () -> Items.IRON_NUGGET, 2)),
    ARCHAEOLOGIST(Pathway.SAVANT, 8, 0x3C9C88, () -> BeyonderItems.ARCHAEOLOGIST_POTION.get(), ingredients(
            BeyonderItems.RELIC_SHARD, 2,
            BeyonderItems.THINKING_COPPER, 1,
            (Supplier<Item>) () -> Items.CLAY_BALL, 1,
            (Supplier<Item>) () -> Items.FLINT, 1)),
    ROBOT(Pathway.MONSTER, 8, 0x80B83C, () -> BeyonderItems.ROBOT_POTION.get(), ingredients(
            BeyonderItems.RECKONING_CRYSTAL, 1,
            BeyonderItems.FORTUNE_CLOVER, 1,
            (Supplier<Item>) () -> Items.REDSTONE, 2,
            (Supplier<Item>) () -> Items.COPPER_INGOT, 1)),
    DOCTOR(Pathway.PLANTER, 8, 0x3E9038, () -> BeyonderItems.DOCTOR_POTION.get(), ingredients(
            BeyonderItems.HEALING_BLOSSOM, 1,
            BeyonderItems.LIVING_SEED, 1,
            (Supplier<Item>) () -> Items.GLISTERING_MELON_SLICE, 1,
            (Supplier<Item>) () -> Items.HONEY_BOTTLE, 1)),
    BEAST_TAMER(Pathway.APOTHECARY, 8, 0xC86482, () -> BeyonderItems.BEAST_TAMER_POTION.get(), ingredients(
            BeyonderItems.BOND_HAIR, 2,
            BeyonderItems.MOONPETAL, 1,
            (Supplier<Item>) () -> Items.BONE, 1,
            (Supplier<Item>) () -> Items.WHEAT, 1)),
    UNWINGED_ANGEL(Pathway.CRIMINAL, 8, 0x941E26, () -> BeyonderItems.UNWINGED_ANGEL_POTION.get(), ingredients(
            BeyonderItems.SHORN_FEATHER, 1,
            BeyonderItems.FELONS_BLOOD, 1,
            (Supplier<Item>) () -> Items.FEATHER, 2,
            BeyonderItems.WRAITH_ASH, 1)),
    LUNATIC(Pathway.PRISONER, 8, 0x8C5638, () -> BeyonderItems.LUNATIC_POTION.get(), ingredients(
            BeyonderItems.MAD_FUSE, 1,
            BeyonderItems.RUSTED_SHACKLE, 1,
            (Supplier<Item>) () -> Items.GUNPOWDER, 1,
            (Supplier<Item>) () -> Items.FERMENTED_SPIDER_EYE, 1)),
    BARBARIAN(Pathway.LAWYER, 8, 0x9C8852, () -> BeyonderItems.BARBARIAN_POTION.get(), ingredients(
            BeyonderItems.RAVAGER_HORN, 1,
            BeyonderItems.OATHBOUND_WAX, 1,
            (Supplier<Item>) () -> Items.LEATHER, 1,
            (Supplier<Item>) () -> Items.IRON_INGOT, 1)),
    SHERIFF(Pathway.ARBITER, 8, 0x4A94CC, () -> BeyonderItems.SHERIFF_POTION.get(), ingredients(
            BeyonderItems.MARSHAL_STAR, 1,
            BeyonderItems.TRIAL_WIND, 1,
            (Supplier<Item>) () -> Items.IRON_INGOT, 1,
            (Supplier<Item>) () -> Items.GOLD_NUGGET, 1));

    private final Pathway pathway;
    private final int sequence;
    private final int smokeColor;
    private final Supplier<Item> result;
    private final Map<Supplier<? extends Item>, Integer> ingredients;

    Formula(Pathway pathway, int sequence, int smokeColor, Supplier<Item> result, Map<Supplier<? extends Item>, Integer> ingredients) {
        this.pathway = pathway;
        this.sequence = sequence;
        this.smokeColor = smokeColor;
        this.result = result;
        this.ingredients = ingredients;
    }

    public Pathway pathway() {
        return pathway;
    }

    public int sequence() {
        return sequence;
    }

    /** Colour of the smoke that rises when this potion finishes brewing (RGB). */
    public int smokeColor() {
        return smokeColor;
    }

    public Item result() {
        return result.get();
    }

    /** Ingredient → count, in the order the formula lists them. */
    public Map<Supplier<? extends Item>, Integer> ingredients() {
        return ingredients;
    }

    // ------------------------------------------------------------------ the brewing minigame

    /** Half the width of the safe temperature band (0..1 scale). Higher Sequences are less forgiving. */
    public float bandHalfWidth() {
        return switch (sequence) {
            case 9 -> 0.145F;
            case 8 -> 0.12F;
            default -> 0.10F;
        };
    }

    /** Width of the "add now" zone on the timing bar (0..1). */
    public float zoneWidth() {
        return switch (sequence) {
            case 9 -> 0.26F;
            case 8 -> 0.21F;
            default -> 0.17F;
        };
    }

    /** Ticks for the timing marker to sweep across the bar and back. */
    public int sweepTicks() {
        return switch (sequence) {
            case 9 -> 42;
            case 8 -> 36;
            default -> 30;
        };
    }

    /** Ticks the steady phases need: warming the base, dissolving each ingredient, letting it settle. */
    public static final int HEAT_TICKS = 50;
    public static final int DISSOLVE_TICKS = 30;
    public static final int SETTLE_TICKS = 40;

    /** The fastest a brew can honestly be finished; the server rejects anything quicker. */
    public int minBrewTicks() {
        int steady = HEAT_TICKS + ingredients.size() * (DISSOLVE_TICKS + 5) + SETTLE_TICKS;
        return (int) (steady * 0.8F);
    }

    public static Formula byIndex(int index) {
        Formula[] all = values();
        return index >= 0 && index < all.length ? all[index] : null;
    }

    private static Map<Supplier<? extends Item>, Integer> ingredients(Object... pairs) {
        Map<Supplier<? extends Item>, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            @SuppressWarnings("unchecked")
            Supplier<? extends Item> item = (Supplier<? extends Item>) pairs[i];
            map.put(item, (Integer) pairs[i + 1]);
        }
        return map;
    }
}
