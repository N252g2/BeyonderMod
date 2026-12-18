package io.github.n252g2.beyonder.test;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.content.CityBlocks;
import io.github.n252g2.beyonder.fog.FogSeat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Beyonder.MODID)
@PrefixGameTestTemplate(false)
public final class FurnitureGameTests {
    private FurnitureGameTests() {}

    @GameTest(template = "empty")
    public static void chairsAndBenchesSeatYou(GameTestHelper h) {
        h.assertTrue(!Double.isNaN(FogSeat.seatHeight(CityBlocks.PARLOUR_CHAIR.get().defaultBlockState())), "a chair is a seat");
        h.assertTrue(!Double.isNaN(FogSeat.seatHeight(CityBlocks.PARK_BENCH.get().defaultBlockState())), "so is a park bench");
        h.assertTrue(Double.isNaN(FogSeat.seatHeight(CityBlocks.PARLOUR_TABLE.get().defaultBlockState())), "a table isn't");
        BlockPos chair = new BlockPos(2, 1, 2);
        h.setBlock(chair, CityBlocks.PARLOUR_CHAIR.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        ServerPlayer p = TestPlayers.quiet(h);
        h.getLevel().addFreshEntity(p);
        try {
            h.assertTrue(FogSeat.sit(p, h.absolutePos(chair)), "you sit down");
            h.assertTrue(p.getVehicle() instanceof FogSeat, "on the chair's seat");
            h.assertTrue(Math.abs(p.getVehicle().getYRot() - Direction.EAST.toYRot()) < 0.1F, "facing the way the chair does");
            h.assertTrue(!FogSeat.sit(TestPlayers.quiet(h), h.absolutePos(chair)), "one to a chair");
        } finally {
            p.stopRiding();
            p.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theDoorsAreDoors(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at.below(), net.minecraft.world.level.block.Blocks.STONE);
        var door = CityBlocks.WALNUT_DOOR.get().defaultBlockState();
        h.setBlock(at, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(at.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        CityBlocks.WALNUT_DOOR.get().setOpen(null, h.getLevel(), h.getLevel().getBlockState(h.absolutePos(at)), h.absolutePos(at), true);
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(at)).getValue(DoorBlock.OPEN), "it opens");
        h.assertTrue(h.getLevel().getBlockState(h.absolutePos(at.above())).getValue(DoorBlock.OPEN), "both halves together");
        h.succeed();
    }
}
