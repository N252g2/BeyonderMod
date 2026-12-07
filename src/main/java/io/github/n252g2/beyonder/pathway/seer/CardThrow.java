package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
        Vec3 end = trail(player, RANGE, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER)));
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.6F);
        LivingEntity target = target(player, RANGE);
        if (target != null) {
            target.hurt(player.damageSources().playerAttack(player), damage(data.sequence()));
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 8, 0.2, 0.2, 0.2, 0.2);
            if (!target.isAlive() && target instanceof Enemy) {
                Acting.perform(player, SeerPathway.CARD_PERFORMANCE);
            }
        } else {
            level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 4, 0.1, 0.1, 0.1, 0.1);
        }
        return true;
    }
}
