package io.github.n252g2.beyonder.pathway.planter;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The Planter pathway (Mother), Sequence 9 so far. Things grow around a Planter: crops and saplings
 * near them grow faster, and Nurture brings on the plants around the block they look at as bone meal
 * would. Sowing, nurturing and harvesting crops are their acts.
 */
public final class PlanterPathway implements PathwayPowers {
    /** Planter: sowing a crop or planting a sapling. */
    public static final Act PLANT = Act.of("plant", Pathway.PLANTER, 9, 1.0F);
    /** Planter: harvesting a ripe crop. */
    public static final Act HARVEST = Act.of("harvest", Pathway.PLANTER, 9, 1.5F);
    /** Planter: bringing plants on with Nurture. */
    public static final Act NURTURE = Act.of("nurture", Pathway.PLANTER, 9, 1.5F);

    public static final Nurture NURTURE_ABILITY = Abilities.register(new Nurture());

    private PlanterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.PLANTER, new PlanterPathway());
        NeoForge.EVENT_BUS.addListener(PlanterPathway::onPlace);
        NeoForge.EVENT_BUS.addListener(PlanterPathway::onBreak);
    }

    /** What a Planter tends: crops, saplings, berry bushes and cocoa. */
    public static boolean tended(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.COCOA);
    }

    /** Green thumb: a few growing things nearby get an extra moment of growth every second. */
    @Override
    public void everySecond(ServerPlayer player, BeyonderData data) {
        ServerLevel level = player.serverLevel();
        RandomSource r = level.random;
        for (int i = 0; i < 6; i++) {
            BlockPos pos = player.blockPosition().offset(r.nextInt(13) - 6, r.nextInt(5) - 2, r.nextInt(13) - 6);
            BlockState state = level.getBlockState(pos);
            if (tended(state) && r.nextFloat() < 0.5F) {
                state.randomTick(level, pos, r);
            }
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tended(event.getPlacedBlock())
                && Beyonders.has(player, Pathway.PLANTER, 9)) {
            Acting.perform(player, PLANT);
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getState().getBlock() instanceof CropBlock crop
                && crop.isMaxAge(event.getState()) && Beyonders.has(player, Pathway.PLANTER, 9)) {
            Acting.perform(player, HARVEST);
        }
    }

    /** Planter, Sequence 9: brings on the plants around the block you look at, as bone meal would. */
    public static final class Nurture extends Ability {
        static final double REACH = 6.0;

        Nurture() {
            super("nurture", Pathway.PLANTER, 9, 6.0F, 100, PlayerAnim.CAST_OTHER);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ServerLevel level = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            List<BlockPos> growing = new ArrayList<>();
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos c = hit.getBlockPos();
                for (BlockPos pos : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
                    BlockState state = level.getBlockState(pos);
                    if (tended(state) && state.getBlock() instanceof BonemealableBlock plant
                            && plant.isValidBonemealTarget(level, pos, state)) {
                        growing.add(pos.immutable());
                    }
                }
            }
            if (growing.isEmpty()) {
                notice(player, "message.beyonder.nurture.nothing");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            for (BlockPos pos : growing) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state)) {
                    plant.performBonemeal(level, level.random, pos, state);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            Acting.perform(player, NURTURE);
            return true;
        }
    }
}
