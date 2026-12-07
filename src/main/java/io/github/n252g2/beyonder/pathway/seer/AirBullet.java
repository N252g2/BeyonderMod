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
import net.minecraft.world.phys.Vec3;

/** Magician, Sequence 7: a snap of the fingers fires a bullet of compressed air. */
public final class AirBullet extends Ability {
    static final double RANGE = 32.0;
    static final float DAMAGE = 9.0F;

    AirBullet() {
        super("air_bullet", Pathway.SEER, 7, 10.0F, 20, PlayerAnim.CAST_AIR_BULLET);
    }

    @Override
    public boolean perform(ServerPlayer player, BeyonderData data) {
        if (!spend(player)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.0F, 1.8F);
        LivingEntity target = target(player, RANGE);
        Vec3 end = target != null ? target.position().add(0.0, target.getBbHeight() * 0.5, 0.0) : reach(player, RANGE);
        Vfx.lineOf(player, Vfx.Kind.AIR_BULLET, hand(player), end);
        if (target != null) {
            Vec3 look = player.getLookAngle();
            target.hurt(player.damageSources().playerAttack(player), DAMAGE);
            target.knockback(0.9, -look.x, -look.z);
            Vfx.of(player, Vfx.Kind.HIT, end, look);
            if (!target.isAlive()) {
                Acting.perform(player, SeerPathway.AIR_BULLET_TRICK);
            }
        }
        return true;
    }
}
