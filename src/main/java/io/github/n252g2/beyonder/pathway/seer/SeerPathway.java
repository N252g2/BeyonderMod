package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Seer pathway: Seer (9), Clown (8), Magician (7) so far.
 *
 * <ul>
 *   <li>Seer: divines (Spirit Pendulum, coin flip) and observes with Spirit Vision.</li>
 *   <li>Clown: Card Throw; Acrobatics (lighter falls). Digests by defeating hostiles with cards.</li>
 *   <li>Magician: Air Bullet, Flame Jump; Paper Substitute (a paper figurine takes a heavy blow).
 *       Digests by tricks: all three count.</li>
 * </ul>
 *
 * This is the pattern for every pathway: its acts, its abilities (registered in wheel order), its
 * passives, and a {@link PathwayPowers} for anything that runs every second.
 */
public final class SeerPathway implements PathwayPowers {
    // ------------------------------------------------------------------ acts (digestion)

    /** Seer: asking the Spirit Pendulum a question. */
    public static final Act DIVINE_PENDULUM = Act.of("pendulum", Pathway.SEER, 9, 6.0F);
    /** Seer: flipping a coin for an answer. */
    public static final Act DIVINE_COIN = Act.of("coin", Pathway.SEER, 9, 3.0F);
    /** Laying a tarot spread. */
    public static final Act DIVINE_TAROT = Act.of("tarot", Pathway.SEER, 9, 5.0F);
    /** Waking from a dream divination. */
    public static final Act DIVINE_DREAM = Act.of("dream", Pathway.SEER, 9, 8.0F);
    /** Seer: watching living things with Spirit Vision open, per second. */
    public static final Act OBSERVE = Act.steady("spirit_vision", Pathway.SEER, 9, 0.15F);
    /** Clown: defeating a hostile creature with a thrown card. */
    public static final Act CARD_PERFORMANCE = Act.of("card", Pathway.SEER, 8, 4.0F);
    /** Magician: felling something with an Air Bullet. */
    public static final Act AIR_BULLET_TRICK = Act.of("air_bullet", Pathway.SEER, 7, 3.0F);
    /** Magician: stepping out of a flame. */
    public static final Act FLAME_JUMP_TRICK = Act.of("flame_jump", Pathway.SEER, 7, 1.5F);
    /** Magician: leaving a paper figurine to take the blow. */
    public static final Act PAPER_TRICK = Act.of("paper", Pathway.SEER, 7, 3.0F);

    // ------------------------------------------------------------------ abilities, in wheel order

    public static final CardThrow CARD_THROW = Abilities.register(new CardThrow());
    public static final AirBullet AIR_BULLET = Abilities.register(new AirBullet());
    public static final FlameJump FLAME_JUMP = Abilities.register(new FlameJump());

    private SeerPathway() {}

    /** Registers the pathway's powers. Called once from the mod's constructor, on both sides. */
    public static void init() {
        Beyonders.registerPowers(Pathway.SEER, new SeerPathway());
        SeerPassives.register();
        Divination.register();
    }

    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        // Observing with Spirit Vision is a Seer's act, when there is something alive to watch.
        if (Beyonders.hasSpiritVision(player) && !Beyonders.free(player) && data.spirituality() > 0.0F
                && hasLivingNearby(player)) {
            Acting.perform(player, OBSERVE);
        }
    }

    private static boolean hasLivingNearby(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16.0),
                e -> e != player && e.isAlive()).isEmpty();
    }
}
