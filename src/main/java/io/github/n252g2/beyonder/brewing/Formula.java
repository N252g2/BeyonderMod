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
            BeyonderItems.STARLIT_LAVENDER, 1));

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
