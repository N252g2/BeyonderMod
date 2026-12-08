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
import io.github.n252g2.beyonder.core.Traits;
import io.github.n252g2.beyonder.vfx.Vfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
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
 * The Planter pathway (Mother), Sequences 9 and 8 so far. Things grow around a Planter: crops and saplings
 * near them grow faster, and Nurture brings on the plants around the block they look at as bone meal
 * would. Sowing, nurturing and harvesting crops are their acts.
 *
 * <p>Doctor (8): Treat closes another's wounds and draws out every poison and sickness in them (or their own, less well, when no one else is near). Treating the hurt is the act: people and villagers most, animals a little.
 */
public final class PlanterPathway implements PathwayPowers {
    /** Planter: sowing a crop or planting a sapling. */
    public static final Act PLANT = Act.of("plant", Pathway.PLANTER, 9, 1.0F);
    /** Planter: harvesting a ripe crop. */
    public static final Act HARVEST = Act.of("harvest", Pathway.PLANTER, 9, 1.5F);
    /** Planter: bringing plants on with Nurture. */
    public static final Act NURTURE = Act.of("nurture", Pathway.PLANTER, 9, 1.5F);
    /** Doctor: treating a hurt person or villager. */
    public static final Act TREAT = Act.of("treat", Pathway.PLANTER, 8, 4.0F);
    /** Doctor: treating a hurt animal. */
    public static final Act TREAT_ANIMAL = Act.of("treat_animal", Pathway.PLANTER, 8, 1.5F);

    public static final Nurture NURTURE_ABILITY = Abilities.register(new Nurture());
    public static final Treat TREAT_ABILITY = Abilities.register(new Treat());

    private PlanterPathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.PLANTER, new PlanterPathway());
        NeoForge.EVENT_BUS.addListener(PlanterPathway::onPlace);
        NeoForge.EVENT_BUS.addListener(PlanterPathway::onBreak);
    }

    @Override
    public List<Traits.Trait> traits(ServerPlayer player, BeyonderData data) {
        return data.sequence() <= 8 ? List.of(Traits.add(Attributes.MAX_HEALTH, 2.0)) : List.of();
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
                    Vfx.of(player, Vfx.Kind.GROW, Vec3.atBottomCenterOf(pos));
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            Acting.perform(player, NURTURE);
            return true;
        }
    }

    /** Doctor, Sequence 8: heals another and draws out their poisons and sicknesses; yourself, less well, if no one is near. */
    public static final class Treat extends Ability {
        static final double RANGE = 6.0;
        static final float HEAL = 8.0F;

        Treat() {
            super("treat", Pathway.PLANTER, 8, 8.0F, 200, PlayerAnim.CAST_OTHER);
        }

        /** Takes every harmful effect off a creature. */
        public static void cure(LivingEntity e) {
            for (MobEffectInstance effect : new ArrayList<>(e.getActiveEffects())) {
                if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    e.removeEffect(effect.getEffect());
                }
            }
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            LivingEntity seen = target(player, RANGE);
            LivingEntity patient = seen != null && !(seen instanceof Enemy) ? seen : player;
            if (!spend(player)) {
                return false;
            }
            boolean hurt = patient.getHealth() < patient.getMaxHealth() || patient.getActiveEffects().stream()
                    .anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL);
            patient.heal(patient == player ? HEAL * 0.5F : HEAL);
            cure(patient);
            Vfx.of(player, Vfx.Kind.HEAL, patient.position());
            player.serverLevel().playSound(null, patient.getX(), patient.getY(), patient.getZ(), SoundEvents.BREWING_STAND_BREW,
                    SoundSource.PLAYERS, 0.8F, 1.3F);
            if (patient != player && hurt) {
                Acting.perform(player, patient instanceof Player || patient instanceof AbstractVillager ? TREAT : TREAT_ANIMAL);
            }
            return true;
        }
    }
}
