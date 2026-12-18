package io.github.n252g2.beyonder.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server balance settings ({@code serverconfig/beyonder-server.toml} in each world, synced to
 * players when they join). Read them through {@link Balance}, which falls back to the defaults
 * before a world is loaded (game tests, the title screen).
 */
public final class BeyonderConfig {
    public static final ModConfigSpec SPEC;

    // Spirituality
    static final ModConfigSpec.IntValue FREED_FALL_BACK;
    static final ModConfigSpec.DoubleValue CORRUPTION_PER_MINUTE;
    static final ModConfigSpec.DoubleValue SPIRITUALITY_BASE;
    static final ModConfigSpec.DoubleValue SPIRITUALITY_PER_SEQUENCE;
    static final ModConfigSpec.DoubleValue REGEN_BASE;
    static final ModConfigSpec.DoubleValue REGEN_PER_SEQUENCE;
    static final ModConfigSpec.DoubleValue SPIRIT_VISION_DRAIN;

    // Digestion
    static final ModConfigSpec.DoubleValue DIGESTION_PACE;
    static final ModConfigSpec.DoubleValue DIGESTION_SLOWDOWN;
    static final ModConfigSpec.IntValue STALE_FORGET_TICKS;
    static final ModConfigSpec.DoubleValue STALE_PENALTY;

    // Loss of control
    static final ModConfigSpec.DoubleValue CALM_PER_SECOND;
    static final ModConfigSpec.DoubleValue RUSHED_POTION_RISK;

    // Abilities
    static final ModConfigSpec.DoubleValue ABILITY_COST_SCALE;
    static final ModConfigSpec.DoubleValue ABILITY_COOLDOWN_SCALE;

    // Trained stats
    static final ModConfigSpec.IntValue STAT_MAX_LEVEL;
    static final ModConfigSpec.DoubleValue STAT_CURVE;
    static final ModConfigSpec.DoubleValue STRENGTH_DAMAGE;
    static final ModConfigSpec.DoubleValue STAMINA_PER_LEVEL;
    static final ModConfigSpec.DoubleValue FORTITUDE_HEALTH;
    static final ModConfigSpec.DoubleValue AGILITY_SPRINT;
    static final ModConfigSpec.DoubleValue TRAIN_STRENGTH;
    static final ModConfigSpec.DoubleValue TRAIN_STAMINA;
    static final ModConfigSpec.DoubleValue TRAIN_FORTITUDE;
    static final ModConfigSpec.DoubleValue TRAIN_AGILITY;

    // Stamina
    static final ModConfigSpec.DoubleValue STAMINA_FISTS;
    static final ModConfigSpec.DoubleValue STAMINA_BLADE;
    static final ModConfigSpec.DoubleValue STAMINA_STAFF;
    static final ModConfigSpec.DoubleValue STAMINA_HEAVY;
    static final ModConfigSpec.DoubleValue STAMINA_GUN;
    static final ModConfigSpec.DoubleValue STAMINA_BOW;
    static final ModConfigSpec.DoubleValue STAMINA_TOOL;
    static final ModConfigSpec.IntValue STAMINA_REGEN_DELAY;
    static final ModConfigSpec.DoubleValue STAMINA_REGEN;
    static final ModConfigSpec.DoubleValue STAMINA_WINDED_UNTIL;
    static final ModConfigSpec.DoubleValue STAMINA_WINDED_SPEED;
    static final ModConfigSpec.DoubleValue COMBAT_EXTRA_TARGETS;
    static final ModConfigSpec.DoubleValue CORRUPTED_CITY_CHANCE;
    static final ModConfigSpec.IntValue CORRUPTED_CITY_CAP;
    // townsfolk
    static final ModConfigSpec.BooleanValue TOWNSFOLK_ENABLED;
    static final ModConfigSpec.IntValue TOWNSFOLK_BY_DAY;
    static final ModConfigSpec.IntValue TOWNSFOLK_AT_NIGHT;
    // outbreaks
    static final ModConfigSpec.BooleanValue OUTBREAKS_ENABLED;
    static final ModConfigSpec.DoubleValue OUTBREAK_CHANCE;
    static final ModConfigSpec.IntValue OUTBREAK_WAVES;
    static final ModConfigSpec.DoubleValue COMBAT_GUARD_COST;
    static final ModConfigSpec.DoubleValue COMBAT_PARRY_SCALE;
    static final ModConfigSpec.IntValue COMBAT_PARRY_LOCKOUT;
    static final ModConfigSpec.DoubleValue COMBAT_RIPOSTE;
    static final ModConfigSpec.IntValue COMBAT_RIPOSTE_TICKS;
    static final ModConfigSpec.IntValue COMBAT_STAGGER_TICKS;
    static final ModConfigSpec.IntValue COMBAT_GUARD_BREAK_TICKS;
    static final ModConfigSpec.DoubleValue COMBAT_PARRY_REFUND;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Spirituality: the pool every power draws from.").push("spirituality");
        SPIRITUALITY_BASE = b.comment("Maximum Spirituality at Sequence 9.")
                .defineInRange("base", 100.0, 1.0, 10000.0);
        SPIRITUALITY_PER_SEQUENCE = b.comment("Extra maximum Spirituality for every Sequence climbed past 9.")
                .defineInRange("perSequence", 70.0, 0.0, 10000.0);
        REGEN_BASE = b.comment("Spirituality regained per second at Sequence 9, while not channelling.")
                .defineInRange("regenBase", 1.0, 0.0, 1000.0);
        REGEN_PER_SEQUENCE = b.comment("Extra regeneration per second for every Sequence climbed past 9.")
                .defineInRange("regenPerSequence", 0.4, 0.0, 1000.0);
        SPIRIT_VISION_DRAIN = b.comment("Spirituality per second that an open Spirit Vision costs at Sequence 9 (less at lower Sequences).")
                .defineInRange("spiritVisionDrain", 2.0, 0.0, 1000.0);
        b.pop();

        b.comment("Digestion: acting out your Sequence digests its potion.").push("digestion");
        DIGESTION_PACE = b.comment("How fast acting digests at Sequence 9 (1 = full value of every act).")
                .defineInRange("pace", 0.25, 0.0, 100.0);
        DIGESTION_SLOWDOWN = b.comment("Each Sequence past 9 digests at this fraction of the one before.")
                .defineInRange("slowdownPerSequence", 0.8, 0.01, 1.0);
        STALE_FORGET_TICKS = b.comment("Ticks for one repeat of the same act to be forgotten (repeats count for less).")
                .defineInRange("staleForgetTicks", 2400, 1, 1_000_000);
        STALE_PENALTY = b.comment("How much each recent repeat of the same act cuts its value (0 = no penalty).")
                .defineInRange("stalePenalty", 0.6, 0.0, 100.0);
        b.pop();

        b.comment("Loss of control.").push("lossOfControl");
        CALM_PER_SECOND = b.comment("Loss of control that fades every second (100 = consumed).")
                .defineInRange("calmPerSecond", 0.1, 0.0, 100.0);
        RUSHED_POTION_RISK = b.comment("Chance scale of a potion going wrong when the last one isn't fully digested.")
                .defineInRange("rushedPotionRisk", 0.9, 0.0, 10.0);
        b.pop();

        b.comment("Death and corruption: one trial life, then a monster (see Corruption).").push("corruption");
        FREED_FALL_BACK = b.comment("How many Sequences a monster player falls back when another player brings them down and they turn human"
                        + " again (never past Sequence 9: they stay on their pathway). Their corruption gifts always stay.")
                .defineInRange("freedFallBack", 2, 0, 9);
        CORRUPTION_PER_MINUTE = b.comment("Corruption a monster player earns for every minute it survives (twice under the crimson moon).")
                .defineInRange("perMinute", 1.0, 0.0, 1000.0);
        b.pop();

        b.comment("Active abilities.").push("abilities");
        ABILITY_COST_SCALE = b.comment("Multiplies the Spirituality cost of every ability.")
                .defineInRange("costScale", 1.0, 0.0, 100.0);
        ABILITY_COOLDOWN_SCALE = b.comment("Multiplies the cooldown of every ability.")
                .defineInRange("cooldownScale", 1.0, 0.0, 100.0);
        b.pop();

        b.comment("Trained stats: Strength, Stamina, Fortitude and Agility grow by doing them.",
                "Level L needs curve x L x L experience in all; experience comes from use (rates below).").push("stats");
        STAT_MAX_LEVEL = b.comment("The highest level each stat can reach.").defineInRange("maxLevel", 50, 1, 1000);
        STAT_CURVE = b.comment("Experience for level L is curve x L squared (24: level 10 at 2,400, level 50 at 60,000).")
                .defineInRange("curve", 24.0, 0.01, 1_000_000.0);
        STRENGTH_DAMAGE = b.comment("Melee damage each Strength level adds.").defineInRange("strengthDamage", 0.2, 0.0, 100.0);
        STAMINA_PER_LEVEL = b.comment("Maximum stamina each Stamina level adds (the pool starts at 20).")
                .defineInRange("staminaPerLevel", 0.5, 0.0, 100.0);
        FORTITUDE_HEALTH = b.comment("Maximum health each Fortitude level adds (2 health is one heart).")
                .defineInRange("fortitudeHealth", 0.5, 0.0, 100.0);
        AGILITY_SPRINT = b.comment("Sprinting speed each Agility level adds, as a fraction (0.005 = half a percent). Walking is untouched.")
                .defineInRange("agilitySprint", 0.005, 0.0, 1.0);
        TRAIN_STRENGTH = b.comment("Strength experience per point of melee damage dealt (at most 20 damage counts per hit).")
                .defineInRange("trainStrength", 1.0, 0.0, 1000.0);
        TRAIN_STAMINA = b.comment("Stamina experience per point of stamina spent.").defineInRange("trainStamina", 3.0, 0.0, 1000.0);
        TRAIN_FORTITUDE = b.comment("Fortitude experience per point of damage taken (falls count half; at most 20 per hit).")
                .defineInRange("trainFortitude", 3.0, 0.0, 1000.0);
        TRAIN_AGILITY = b.comment("Agility experience per block sprinted.").defineInRange("trainAgility", 0.2, 0.0, 1000.0);
        b.pop();

        b.comment("Stamina: every weapon swing spends some, by the kind of weapon; out of stamina, swings slow down.").push("stamina");
        STAMINA_FISTS = b.comment("Cost of a swing with bare hands or a non-weapon item.").defineInRange("fists", 1.0, 0.0, 1000.0);
        STAMINA_BLADE = b.comment("Cost of a swing with a sword or other blade.").defineInRange("blade", 2.0, 0.0, 1000.0);
        STAMINA_STAFF = b.comment("Cost of a swing with a staff or trident.").defineInRange("staff", 2.5, 0.0, 1000.0);
        STAMINA_HEAVY = b.comment("Cost of a swing with a heavy weapon (greatsword, axe, mace).").defineInRange("heavy", 4.0, 0.0, 1000.0);
        STAMINA_GUN = b.comment("Cost of hitting with a gun (firing costs nothing).").defineInRange("gun", 1.5, 0.0, 1000.0);
        STAMINA_BOW = b.comment("Cost of hitting with a bow or crossbow (shooting costs nothing).").defineInRange("bow", 1.0, 0.0, 1000.0);
        STAMINA_TOOL = b.comment("Cost of a swing with a pickaxe, shovel or hoe.").defineInRange("tool", 1.5, 0.0, 1000.0);
        STAMINA_REGEN_DELAY = b.comment("Ticks after the last swing before stamina starts coming back.")
                .defineInRange("regenDelay", 20, 0, 1200);
        STAMINA_REGEN = b.comment("Stamina regained per second, as a fraction of the maximum.").defineInRange("regen", 0.25, 0.0, 100.0);
        STAMINA_WINDED_UNTIL = b.comment("Once out of stamina, swings stay slow until it is back to this fraction of the maximum.")
                .defineInRange("windedUntil", 0.3, 0.0, 1.0);
        STAMINA_WINDED_SPEED = b.comment("Attack speed while winded, as a fraction of normal (0.5 = half as fast).")
                .defineInRange("windedSpeed", 0.5, 0.05, 1.0);
        b.pop();

        b.comment("Melee combat: combos, swing arcs, the guard and parrying (see the combat package).").push("combat");
        COMBAT_EXTRA_TARGETS = b.comment("Share of a swing's damage dealt to every target after the first. Sweeping Edge raises it",
                "(level III to full damage).").defineInRange("extraTargets", 0.6, 0.0, 1.0);
        COMBAT_GUARD_COST = b.comment("Stamina spent for each point of damage the guard stops (heavy weapons cost half again more).")
                .defineInRange("guardCost", 1.0, 0.0, 100.0);
        COMBAT_PARRY_SCALE = b.comment("Scales every weapon's parry window (the ticks after raising the guard in which a blow is parried).")
                .defineInRange("parryScale", 1.0, 0.0, 10.0);
        COMBAT_PARRY_LOCKOUT = b.comment("Ticks after lowering the guard before raising it again can parry (no parry by spamming); never less than the weapon's own parry window.")
                .defineInRange("parryLockout", 10, 0, 200);
        COMBAT_RIPOSTE = b.comment("Damage multiplier of the first swing to land after a parry.").defineInRange("riposte", 1.5, 1.0, 10.0);
        COMBAT_RIPOSTE_TICKS = b.comment("Ticks after a parry in which that swing must land.").defineInRange("riposteTicks", 30, 0, 200);
        COMBAT_STAGGER_TICKS = b.comment("Ticks a parried attacker is staggered (players two thirds as long).")
                .defineInRange("staggerTicks", 30, 0, 400);
        COMBAT_GUARD_BREAK_TICKS = b.comment("Ticks a broken guard can't be raised again.").defineInRange("guardBreakTicks", 40, 0, 400);
        COMBAT_PARRY_REFUND = b.comment("Stamina a parry gives back.").defineInRange("parryRefund", 3.0, 0.0, 100.0);
        b.pop();

        b.comment("The Corrupted: where they come. They live in biomes tagged #beyonder:corrupted_grounds; elsewhere they only",
                "come on a crimson night, and only into the city. Nothing from vanilla spawns by itself.").push("corrupted");
        CORRUPTED_CITY_CHANCE = b.comment("On a crimson night, the chance each spawn attempt in the city lets a Corrupted in.")
                .defineInRange("cityChance", 0.35, 0.0, 1.0);
        CORRUPTED_CITY_CAP = b.comment("On a crimson night, no more come while this many are already within 48 blocks.")
                .defineInRange("cityCap", 10, 0, 200);
        b.pop();

        b.comment("Townsfolk: passers-by who walk Tingen's streets to fill them. They come only into the finished city, around",
                "players in it, are never saved and can't be hurt by players; none come on a crimson night.").push("townsfolk");
        TOWNSFOLK_ENABLED = b.comment("Whether passers-by walk the city at all.").define("enabled", true);
        TOWNSFOLK_BY_DAY = b.comment("By day, passers-by kept within 40 blocks of each player in the city (half at dawn and dusk).")
                .defineInRange("byDay", 14, 0, 60);
        TOWNSFOLK_AT_NIGHT = b.comment("At night, passers-by kept within 40 blocks of each player in the city.")
                .defineInRange("atNight", 4, 0, 60);
        b.pop();

        b.comment("Monster outbreaks: on a crimson night a breach may tear open on a street of Tingen near someone in the city,",
                "and the Corrupted pour out in waves. Holding it pays every defender in silver.").push("outbreaks");
        OUTBREAKS_ENABLED = b.comment("Whether outbreaks happen at all (ops can still open one with /beyonder outbreak start).")
                .define("enabled", true);
        OUTBREAK_CHANCE = b.comment("The chance of an outbreak on each crimson night with someone in the city.")
                .defineInRange("chance", 0.75, 0.0, 1.0);
        OUTBREAK_WAVES = b.comment("How many waves come out of the breach (the last brings a champion).")
                .defineInRange("waves", 3, 1, 10);
        b.pop();

        SPEC = b.build();
    }

    private BeyonderConfig() {}
}
