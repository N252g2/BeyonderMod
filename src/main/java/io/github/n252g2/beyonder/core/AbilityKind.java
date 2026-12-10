package io.github.n252g2.beyonder.core;

import java.util.Map;
import net.minecraft.network.chat.Component;

/**
 * What a power is for. Attack, defence and healing powers go on the ability bar (keys 1 to 9); utility
 * powers (moving, sensing, divining, stealing, growing...) stay on the wheel (hold G, then R to use).
 * A new power is listed here by id; one missing from the list counts as utility.
 */
public enum AbilityKind {
    ATTACK("attack", 0xFFD05040),
    DEFENCE("defence", 0xFF5A9AD8),
    HEALING("healing", 0xFF6AC86A),
    UTILITY("utility", 0xFFB8A888);

    private static final Map<String, AbilityKind> KINDS = Map.ofEntries(
            // attack: harm, weaken or turn foes, or make your own blows count
            Map.entry("card_throw", ATTACK), Map.entry("air_bullet", ATTACK), Map.entry("cleaving_blow", ATTACK),
            Map.entry("iron_fist", ATTACK), Map.entry("ground_smash", ATTACK), Map.entry("holy_light", ATTACK),
            Map.entry("lay_to_rest", ATTACK), Map.entry("dirty_trick", ATTACK), Map.entry("bloodlust", ATTACK),
            Map.entry("objection", ATTACK), Map.entry("calculate", ATTACK), Map.entry("analyse", ATTACK),
            Map.entry("instigate", ATTACK), Map.entry("provoke", ATTACK), Map.entry("rage", ATTACK),
            Map.entry("frenzy", ATTACK), Map.entry("song_of_courage", ATTACK),
            // defence: escape, hold off or blunt what comes at you
            Map.entry("vanish", DEFENCE), Map.entry("halt", DEFENCE), Map.entry("counterstance", DEFENCE),
            Map.entry("flash_trick", DEFENCE), Map.entry("break_free", DEFENCE), Map.entry("jurisdiction", DEFENCE),
            Map.entry("midnight_poem", DEFENCE), Map.entry("deduce", DEFENCE), Map.entry("silver_tongue", DEFENCE),
            Map.entry("bury", DEFENCE),
            // healing
            Map.entry("remedy", HEALING), Map.entry("treat", HEALING));

    private final String id;
    private final int colour;

    AbilityKind(String id, int colour) {
        this.id = id;
        this.colour = colour;
    }

    public static AbilityKind of(String abilityId) {
        return KINDS.getOrDefault(abilityId, UTILITY);
    }

    public String id() {
        return id;
    }

    /** ARGB, for the kind's glyph and headings. */
    public int colour() {
        return colour;
    }

    /** Whether powers of this kind go on the ability bar (the rest stay on the wheel). */
    public boolean onBar() {
        return this != UTILITY;
    }

    public Component title() {
        return Component.translatable("ability_kind.beyonder." + id);
    }
}
