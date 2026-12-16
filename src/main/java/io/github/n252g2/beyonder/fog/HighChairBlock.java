package io.github.n252g2.beyonder.fog;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A tall high-backed chair of dark bronze and crimson velvet. Facing is the way its sitter looks. Right click to sit. */
public class HighChairBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<HighChairBlock> CODEC = simpleCodec(HighChairBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape seat = Block.box(1, 0, 1, 15, 10, 15);
            VoxelShape back = switch (d) {
                case NORTH -> Block.box(1, 10, 13, 15, 24, 15);
                case SOUTH -> Block.box(1, 10, 1, 15, 24, 3);
                case EAST -> Block.box(1, 10, 1, 3, 24, 15);
                default -> Block.box(13, 10, 1, 15, 24, 15);
            };
            SHAPES.put(d, Shapes.or(seat, back));
        }
    }

    public HighChairBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && !player.isPassenger()) {
            FogSeat.sit(player, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
