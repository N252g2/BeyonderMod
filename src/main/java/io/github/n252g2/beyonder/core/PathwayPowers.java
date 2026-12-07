package io.github.n252g2.beyonder.core;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a pathway adds to the shared Beyonder rules, beyond its abilities and passives (which it
 * registers itself). One per pathway, registered with {@link Beyonders#registerPowers}.
 */
public interface PathwayPowers {
    /** Once a second for every Beyonder of this pathway, on the server: steady acts, upkeep. */
    default void everySecond(ServerPlayer player, BeyonderData data) {}

    /** Right after a player becomes a Beyonder of this pathway or advances to a new Sequence of it. */
    default void onReach(ServerPlayer player, BeyonderData data) {}

    /**
     * The attribute bonuses this player has now (see {@link Traits}). Asked once a second, so a
     * trait may depend on the moment (stronger at night).
     */
    default List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return List.of();
    }

    /** How fast Spirituality comes back for this player, as a factor of the usual rate. */
    default float regenFactor(BeyonderData data) {
        return 1.0F;
    }
}
