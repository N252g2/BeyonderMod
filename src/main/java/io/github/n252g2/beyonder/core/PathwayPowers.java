package io.github.n252g2.beyonder.core;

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
}
