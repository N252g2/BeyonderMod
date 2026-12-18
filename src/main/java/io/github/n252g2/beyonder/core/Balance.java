package io.github.n252g2.beyonder.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Every tunable number of the Beyonder rules, in one place. Values come from the server config
 * ({@link BeyonderConfig}); before it is loaded the defaults apply.
 */
public final class Balance {
    private Balance() {}

    private static double get(ModConfigSpec.DoubleValue value) {
        return BeyonderConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static int get(ModConfigSpec.IntValue value) {
        return BeyonderConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static boolean get(ModConfigSpec.BooleanValue value) {
        return BeyonderConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    // ------------------------------------------------------------------ corruption

    /** How many Sequences a monster player falls back when brought down and turned human again. */
    public static int freedFallBack() {
        return BeyonderConfig.SPEC.isLoaded() ? BeyonderConfig.FREED_FALL_BACK.get() : BeyonderConfig.FREED_FALL_BACK.getDefault();
    }

    /** Corruption a monster earns per minute survived. */
    public static float corruptionPerMinute() {
        return (float) get(BeyonderConfig.CORRUPTION_PER_MINUTE);
    }

    /** How many Sequences past 9 (0 at Sequence 9, 9 at Sequence 0). */
    private static int climbed(int sequence) {
        return Math.max(0, 9 - sequence);
    }

    // ------------------------------------------------------------------ spirituality

    /** Maximum Spirituality for a Sequence: it grows with every potion. Mortals have none. */
    public static float maxSpirituality(int sequence) {
        if (sequence >= Pathway.MORTAL) {
            return 0.0F;
        }
        return (float) (get(BeyonderConfig.SPIRITUALITY_BASE) + climbed(sequence) * get(BeyonderConfig.SPIRITUALITY_PER_SEQUENCE));
    }

    /** Spirituality regained per second while not channelling. */
    public static float regenPerSecond(int sequence) {
        if (sequence >= Pathway.MORTAL) {
            return 0.0F;
        }
        return (float) (get(BeyonderConfig.REGEN_BASE) + climbed(sequence) * get(BeyonderConfig.REGEN_PER_SEQUENCE));
    }

    /** What an open Spirit Vision costs per second: cheaper the further you have climbed. */
    public static float spiritVisionDrain(int sequence) {
        float base = (float) get(BeyonderConfig.SPIRIT_VISION_DRAIN);
        return Math.max(base * 0.4F, base - climbed(sequence) * base * 0.15F);
    }

    /** Loss of control from running dry with Spirit Vision open. */
    public static final float DRY_VISION_LOSS = 8.0F;

    // ------------------------------------------------------------------ digestion

    /** How fast a Sequence digests: a quarter speed at 9 by default, slower for every Sequence after. */
    public static float digestionPace(int sequence) {
        return (float) (get(BeyonderConfig.DIGESTION_PACE) * Math.pow(get(BeyonderConfig.DIGESTION_SLOWDOWN), climbed(sequence)));
    }

    /** Ticks for one repeat of an act to be forgotten. */
    public static float staleForgetTicks() {
        return get(BeyonderConfig.STALE_FORGET_TICKS);
    }

    /** How much each remembered repeat divides an act's value by (1 + penalty x repeats). */
    public static float stalePenalty() {
        return (float) get(BeyonderConfig.STALE_PENALTY);
    }

    // ------------------------------------------------------------------ loss of control

    public static float calmPerSecond() {
        return (float) get(BeyonderConfig.CALM_PER_SECOND);
    }

    /** Above this, the madness starts to show: darkness and a heartbeat now and then. */
    public static final float UNSETTLED = 50.0F;

    /** Chance scale that a potion taken before the last one is digested goes wrong. */
    public static float rushedPotionRisk() {
        return (float) get(BeyonderConfig.RUSHED_POTION_RISK);
    }

    // ------------------------------------------------------------------ abilities

    public static float abilityCost(float base) {
        return base * (float) get(BeyonderConfig.ABILITY_COST_SCALE);
    }

    public static int abilityCooldown(int baseTicks) {
        return Math.max(0, Math.round(baseTicks * (float) get(BeyonderConfig.ABILITY_COOLDOWN_SCALE)));
    }

    // ------------------------------------------------------------------ trained stats and stamina

    public static int statMaxLevel() {
        return get(BeyonderConfig.STAT_MAX_LEVEL);
    }

    public static float statCurve() {
        return (float) get(BeyonderConfig.STAT_CURVE);
    }

    public static float strengthDamage() {
        return (float) get(BeyonderConfig.STRENGTH_DAMAGE);
    }

    public static float staminaPerLevel() {
        return (float) get(BeyonderConfig.STAMINA_PER_LEVEL);
    }

    public static float fortitudeHealth() {
        return (float) get(BeyonderConfig.FORTITUDE_HEALTH);
    }

    public static float agilitySprint() {
        return (float) get(BeyonderConfig.AGILITY_SPRINT);
    }

    public static float trainStrength() {
        return (float) get(BeyonderConfig.TRAIN_STRENGTH);
    }

    public static float trainStamina() {
        return (float) get(BeyonderConfig.TRAIN_STAMINA);
    }

    public static float trainFortitude() {
        return (float) get(BeyonderConfig.TRAIN_FORTITUDE);
    }

    public static float trainAgility() {
        return (float) get(BeyonderConfig.TRAIN_AGILITY);
    }

    /** What one swing costs, by the kind of thing swung. */
    public static float swingCost(Equipment.Kind kind, boolean tool, boolean weapon) {
        if (tool) {
            return (float) get(BeyonderConfig.STAMINA_TOOL);
        }
        if (!weapon) {
            return (float) get(BeyonderConfig.STAMINA_FISTS);
        }
        return (float) switch (kind) {
            case FISTS -> get(BeyonderConfig.STAMINA_FISTS);
            case BLADE -> get(BeyonderConfig.STAMINA_BLADE);
            case STAFF -> get(BeyonderConfig.STAMINA_STAFF);
            case HEAVY -> get(BeyonderConfig.STAMINA_HEAVY);
            case GUN -> get(BeyonderConfig.STAMINA_GUN);
            case BOW -> get(BeyonderConfig.STAMINA_BOW);
        };
    }

    public static int staminaRegenDelay() {
        return get(BeyonderConfig.STAMINA_REGEN_DELAY);
    }

    public static float staminaRegen() {
        return (float) get(BeyonderConfig.STAMINA_REGEN);
    }

    public static float windedUntil() {
        return (float) get(BeyonderConfig.STAMINA_WINDED_UNTIL);
    }

    public static float windedSpeed() {
        return (float) get(BeyonderConfig.STAMINA_WINDED_SPEED);
    }

    // ------------------------------------------------------------------ combat

    public static float extraTargets() {
        return (float) get(BeyonderConfig.COMBAT_EXTRA_TARGETS);
    }

    public static float guardCost() {
        return (float) get(BeyonderConfig.COMBAT_GUARD_COST);
    }

    public static float parryScale() {
        return (float) get(BeyonderConfig.COMBAT_PARRY_SCALE);
    }

    public static int parryLockout() {
        return get(BeyonderConfig.COMBAT_PARRY_LOCKOUT);
    }

    public static float riposte() {
        return (float) get(BeyonderConfig.COMBAT_RIPOSTE);
    }

    public static int riposteTicks() {
        return get(BeyonderConfig.COMBAT_RIPOSTE_TICKS);
    }

    public static int staggerTicks() {
        return get(BeyonderConfig.COMBAT_STAGGER_TICKS);
    }

    public static int guardBreakTicks() {
        return get(BeyonderConfig.COMBAT_GUARD_BREAK_TICKS);
    }

    public static float parryRefund() {
        return (float) get(BeyonderConfig.COMBAT_PARRY_REFUND);
    }

    // ------------------------------------------------------------------ the Corrupted

    public static float corruptedCityChance() {
        return (float) get(BeyonderConfig.CORRUPTED_CITY_CHANCE);
    }

    public static int corruptedCityCap() {
        return get(BeyonderConfig.CORRUPTED_CITY_CAP);
    }

    // ------------------------------------------------------------------ townsfolk

    public static boolean townsfolkEnabled() {
        return get(BeyonderConfig.TOWNSFOLK_ENABLED);
    }

    public static int townsfolkByDay() {
        return get(BeyonderConfig.TOWNSFOLK_BY_DAY);
    }

    public static int townsfolkAtNight() {
        return get(BeyonderConfig.TOWNSFOLK_AT_NIGHT);
    }

    // ------------------------------------------------------------------ outbreaks

    public static boolean outbreaksEnabled() {
        return get(BeyonderConfig.OUTBREAKS_ENABLED);
    }

    public static float outbreakChance() {
        return (float) get(BeyonderConfig.OUTBREAK_CHANCE);
    }

    public static int outbreakWaves() {
        return get(BeyonderConfig.OUTBREAK_WAVES);
    }
}
