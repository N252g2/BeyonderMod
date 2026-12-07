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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * The Apprentice pathway (Door), Sequence 9 so far. An Apprentice opens doors where there are none:
 * Door Opening steps through the wall in front of them to the open space beyond. Passing through
 * walls is their act, and slipping away from something that hunts them counts most.
 */
public final class ApprenticePathway implements PathwayPowers {
    /** Apprentice: passing through a wall. */
    public static final Act DOOR = Act.of("door_opening", Pathway.APPRENTICE, 9, 3.0F);
    /** Apprentice: passing through a wall to get away from something hunting you. */
    public static final Act ESCAPE = Act.of("door_escape", Pathway.APPRENTICE, 9, 6.0F);

    public static final DoorOpening DOOR_OPENING = Abilities.register(new DoorOpening());

    private ApprenticePathway() {}

    public static void init() {
        Beyonders.registerPowers(Pathway.APPRENTICE, new ApprenticePathway());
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
            level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 1.0, from.z, 40, 0.3, 0.8, 0.3, 0.4);
            level.playSound(null, from.x, from.y, from.z, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 0.9F, 0.7F);
            player.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
            player.resetFallDistance();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.getX() + 0.5, to.getY() + 1.0, to.getZ() + 0.5, 30, 0.3, 0.8, 0.3, 0.05);
            level.playSound(null, to, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.PLAYERS, 0.9F, 0.8F);
            Acting.perform(player, hunted ? ESCAPE : DOOR);
            return true;
        }
    }
}
