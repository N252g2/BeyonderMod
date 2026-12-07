package io.github.n252g2.beyonder.pathway.seer;

import io.github.n252g2.beyonder.content.TingenBlocks;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PlayerAnim;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Magician, Sequence 7: steps into a nearby flame and out of another one where you are looking. */
public final class FlameJump extends Ability {
    static final double RANGE = 24.0;
    /** How far from where you look a flame may be. */
    static final int SEARCH = 4;

    FlameJump() {
        super("flame_jump", Pathway.SEER, 7, 16.0F, 30, PlayerAnim.CAST_FLAME);
    }

    @Override
    public boolean perform(ServerPlayer player, BeyonderData data) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 aim = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();

        BlockPos flame = nearestFlame(level, BlockPos.containing(aim), SEARCH);
        if (flame == null) {
            player.displayClientMessage(Component.translatable("message.beyonder.flame_jump.no_flame")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        BlockPos landing = standingSpot(level, flame);
        if (landing == null) {
            player.displayClientMessage(Component.translatable("message.beyonder.flame_jump.no_room")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (!spend(player)) {
            return false;
        }
        burst(level, player.position(), ParticleTypes.FLAME);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
        player.teleportTo(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5);
        player.resetFallDistance();
        burst(level, player.position(), ParticleTypes.FLAME);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.6F);
        Acting.perform(player, SeerPathway.FLAME_JUMP_TRICK);
        return true;
    }

    static BlockPos nearestFlame(BlockGetter level, BlockPos around, int radius) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-radius, -radius, -radius), around.offset(radius, radius, radius))) {
            if (isFlame(level.getBlockState(pos))) {
                double dist = pos.distSqr(around);
                if (dist < bestDistance) {
                    bestDistance = dist;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    /** Open fire, torches, lanterns, gas lamps, and lit campfires and candles. */
    static boolean isFlame(BlockState state) {
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)
                || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH) || state.is(Blocks.LANTERN)
                || state.is(Blocks.SOUL_LANTERN) || state.is(TingenBlocks.GAS_LAMP.get())) {
            return true;
        }
        boolean litBlock = state.is(BlockTags.CAMPFIRES) || state.is(BlockTags.CANDLES);
        return litBlock && state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
    }

    /** Room for a body beside the flame: above first, then the sides, then below. */
    static BlockPos standingSpot(BlockGetter level, BlockPos flame) {
        BlockPos[] tries = {flame.above(), flame.north(), flame.south(), flame.east(), flame.west(), flame.below()};
        for (BlockPos pos : tries) {
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    && !isFlame(level.getBlockState(pos))) {
                return pos;
            }
        }
        return null;
    }
}
