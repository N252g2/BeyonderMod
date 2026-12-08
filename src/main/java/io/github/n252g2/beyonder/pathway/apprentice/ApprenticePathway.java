package io.github.n252g2.beyonder.pathway.apprentice;

import io.github.n252g2.beyonder.core.Abilities;
import io.github.n252g2.beyonder.core.Ability;
import io.github.n252g2.beyonder.core.Act;
import io.github.n252g2.beyonder.core.Acting;
import io.github.n252g2.beyonder.core.BeyonderData;
import io.github.n252g2.beyonder.core.Beyonders;
import io.github.n252g2.beyonder.core.Pathway;
import io.github.n252g2.beyonder.core.PathwayPowers;
import io.github.n252g2.beyonder.core.PlayerAnim;
import io.github.n252g2.beyonder.core.Timed;
import io.github.n252g2.beyonder.vfx.Vfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * The Apprentice pathway (Door), Sequences 9 and 8 so far. An Apprentice opens doors where there are none:
 * Door Opening steps through the wall in front of them to the open space beyond. Passing through
 * walls is their act, and slipping away from something that hunts them counts most.
 *
 * <p>Trickmaster (8): Flash Trick, a burst of light from the hand that dazzles the hostile creatures in front of you so they lose you for a moment. Tricks are the act: dazzling something that hunts you, and Door Opening still counts.
 */
public final class ApprenticePathway implements PathwayPowers {
    /** Apprentice: passing through a wall. */
    public static final Act DOOR = Act.of("door_opening", Pathway.APPRENTICE, 9, 3.0F);
    /** Apprentice: passing through a wall to get away from something hunting you. */
    public static final Act ESCAPE = Act.of("door_escape", Pathway.APPRENTICE, 9, 6.0F);
    /** Trickmaster: dazzling hostile creatures with a Flash Trick. */
    public static final Act FLASH = Act.of("flash_trick", Pathway.APPRENTICE, 8, 3.0F);
    /** Trickmaster: a door where there is none is still a trick. */
    public static final Act DOOR_TRICK = Act.of("door_trick", Pathway.APPRENTICE, 8, 1.5F);

    /** Creatures a Flash Trick dazzled, and who dazzled them: they can't find that person again for a moment. */
    static final Timed.Link DAZZLED = new Timed.Link();

    public static final DoorOpening DOOR_OPENING = Abilities.register(new DoorOpening());
    public static final FlashTrick FLASH_TRICK = Abilities.register(new FlashTrick());

    private ApprenticePathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.APPRENTICE, new ApprenticePathway());
        NeoForge.EVENT_BUS.addListener(ApprenticePathway::onTarget);
    }

    /** Apprentice, Sequence 9: steps through the wall ahead (up to three blocks thick) to the open space beyond. */
    public static final class DoorOpening extends Ability {
        static final int MAX_THICKNESS = 3;

        DoorOpening() {
            super("door_opening", Pathway.APPRENTICE, 9, 10.0F, 60, PlayerAnim.CAST_OTHER);
        }

        /**
         * Where a door through the wall ahead of these feet would lead: the first place, past at least one
         * solid block, with room to stand. Null if there is no wall, it is too thick, or it can't be passed.
         */
        public static BlockPos destination(ServerLevel level, BlockPos feet, Direction facing) {
            for (int i = 1; i <= MAX_THICKNESS + 1; i++) {
                BlockPos at = feet.relative(facing, i);
                if (passable(level, at) && passable(level, at.above())) {
                    return i > 1 ? at : null;
                }
                if (unbreakable(level, at) || unbreakable(level, at.above())) {
                    return null;
                }
            }
            return null;
        }

        private static boolean passable(ServerLevel level, BlockPos pos) {
            return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && !level.getFluidState(pos).is(FluidTags.LAVA);
        }

        private static boolean unbreakable(ServerLevel level, BlockPos pos) {
            return level.getBlockState(pos).getDestroySpeed(level, pos) < 0.0F;
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            ServerLevel level = player.serverLevel();
            BlockPos to = destination(level, player.blockPosition(), player.getDirection());
            if (to == null) {
                notice(player, "message.beyonder.door_opening.no_way");
                return false;
            }
            if (!spend(player)) {
                return false;
            }
            boolean hunted = !level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12.0),
                    m -> m.isAlive() && m.getTarget() == player).isEmpty();
            Vec3 from = player.position();
            Vec3 facing = Vec3.atLowerCornerOf(player.getDirection().getNormal());
            Vfx.of(player, Vfx.Kind.DOOR, from, facing);
            level.playSound(null, from.x, from.y, from.z, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 0.9F, 0.7F);
            player.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
            player.resetFallDistance();
            Vfx.of(player, Vfx.Kind.DOOR, Vec3.atBottomCenterOf(to), facing.reverse());
            level.playSound(null, to, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.PLAYERS, 0.9F, 0.8F);
            Acting.perform(player, hunted ? ESCAPE : DOOR);
            Acting.perform(player, DOOR_TRICK);
            return true;
        }
    }

    private static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && DAZZLED.is(event.getEntity(), player)) {
            event.setCanceled(true);
        }
    }

    /** Trickmaster, Sequence 8: a burst of light from the hand dazzles the hostile creatures in front of you. */
    public static final class FlashTrick extends Ability {
        static final double RANGE = 7.0;
        static final int DAZZLE_TICKS = 60;

        FlashTrick() {
            super("flash_trick", Pathway.APPRENTICE, 8, 8.0F, 200, PlayerAnim.CAST_OTHER);
        }

        /** Whether a flash from this player reaches that creature: close, and in front of them. */
        public static boolean dazzles(ServerPlayer player, LivingEntity e) {
            Vec3 to = e.getEyePosition().subtract(player.getEyePosition());
            return to.length() <= RANGE && (to.length() < 1.5 || to.normalize().dot(player.getLookAngle()) > 0.5);
        }

        @Override
        public boolean perform(ServerPlayer player, BeyonderData data) {
            if (!spend(player)) {
                return false;
            }
            ServerLevel level = player.serverLevel();
            int dazzled = 0;
            for (Mob m : hostilesAround(player, RANGE)) {
                if (!dazzles(player, m)) {
                    continue;
                }
                m.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DAZZLE_TICKS, 0));
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DAZZLE_TICKS, 1));
                if (m.getTarget() == player) {
                    m.setTarget(null);
                }
                m.getNavigation().stop();
                DAZZLED.set(m, player, DAZZLE_TICKS);
                dazzled++;
            }
            Vec3 flash = hand(player).add(player.getLookAngle().scale(0.8));
            Vfx.of(player, Vfx.Kind.VANISH, flash);
            Vfx.of(player, Vfx.Kind.HIT, flash, player.getLookAngle());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST,
                    SoundSource.PLAYERS, 0.8F, 1.6F);
            if (dazzled > 0) {
                Acting.perform(player, FLASH);
            }
            return true;
        }
    }
}
