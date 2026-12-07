package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.vfx.Vfx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** Clown, Sequence 8: throws a card hardened like a blade. Defeating hostiles with it is a Clown's act. */
public final class CardThrow extends Ability {
    static final double RANGE = 24.0;

    CardThrow() {
        super("card_throw", Pathway.SEER, 8, 6.0F, 12, PlayerAnim.CAST_CARD);
    }

    /** Hits harder the further the thrower has climbed. */
    static float damage(int sequence) {
        return 5.0F + Math.max(0, 8 - sequence);
    }

    @Override
    public boolean perform(ServerPlayer player, BeyonderData data) {
        if (!spend(player)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.6F);
        LivingEntity target = target(player, RANGE);
        Vec3 end = target != null ? target.position().add(0.0, target.getBbHeight() * 0.6, 0.0) : reach(player, RANGE);
        Vfx.lineOf(player, Vfx.Kind.CARD, hand(player), end);
        if (target != null) {
            target.hurt(player.damageSources().playerAttack(player), damage(data.sequence()));
            Vfx.of(player, Vfx.Kind.HIT, end, player.getLookAngle());
            if (!target.isAlive() && target instanceof Enemy) {
                Acting.perform(player, SeerPathway.CARD_PERFORMANCE);
            }
        } else {
            Vfx.play(level, Vfx.Kind.BULLET_HIT, end, player.getLookAngle(), 0xF4EEDC, 0.6F);
        }
        return true;
    }
}
