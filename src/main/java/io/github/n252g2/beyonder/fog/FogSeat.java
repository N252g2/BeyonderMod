package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.block.TingenFacingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The unseen seat of anything you can sit on: the high-backed chairs above the fog, and Tingen's park
 * benches and parlour chairs (block.TingenFacingBlock). Sit with a right click, stand up by crouching.
 * Gone once nobody sits on it.
 */
public class FogSeat extends Entity {
    /** How far above the chair's foot the seat sits (the sitter's hips on the cushion). */
    static final double HEIGHT = 0.55;

    public FogSeat(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** How high this block seats someone (blocks above its foot), or NaN if it isn't a seat. */
    public static double seatHeight(BlockState state) {
        if (state.getBlock() instanceof HighChairBlock) {
            return HEIGHT;
        }
        return state.getBlock() instanceof TingenFacingBlock t ? t.kind().seat : Double.NaN;
    }

    /** Seats a player on the chair at this spot, if nobody's on it. */
    public static boolean sit(Player player, BlockPos chair) {
        Level level = player.level();
        BlockState state = level.getBlockState(chair);
        double height = seatHeight(state);
        if (Double.isNaN(height)) {
            return false;
        }
        if (!level.getEntitiesOfClass(FogSeat.class, new AABB(chair)).isEmpty()) {
            return false;
        }
        FogSeat seat = new FogSeat(GrayFog.SEAT.get(), level);
        Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
        seat.moveTo(chair.getX() + 0.5, chair.getY() + height, chair.getZ() + 0.5, facing.toYRot(), 0.0F);
        level.addFreshEntity(seat);
        return player.startRiding(seat, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (getPassengers().isEmpty() && tickCount > 10
                || Double.isNaN(seatHeight(level().getBlockState(blockPosition()))))) {
            ejectPassengers();
            discard();
        }
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.ZERO;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        if (passenger instanceof LivingEntity living) {
            living.setYBodyRot(getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockState state = level().getBlockState(blockPosition());
        Direction facing = Double.isNaN(seatHeight(state)) ? Direction.NORTH : state.getValue(HorizontalDirectionalBlock.FACING);
        return Vec3.atBottomCenterOf(blockPosition().relative(facing.getOpposite()));
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
