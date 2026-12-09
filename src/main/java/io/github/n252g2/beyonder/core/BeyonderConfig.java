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

        SPEC = b.build();
    }

    private BeyonderConfig() {}
}
