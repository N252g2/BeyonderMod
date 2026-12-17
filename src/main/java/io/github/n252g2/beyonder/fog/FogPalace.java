package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.pathway.seer.Divination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * The palace above the gray fog, built once in its own dimension: a long hall of dark stone traced with
 * teal copper, open to the
 * mist, ringed by ribbed pillars, with the long bronze table down its middle and a high-backed chair for
 * every card, in the order of the cards. The Fool's stands on a dais at the head between candle posts, under
 * a great round window; I to X run down his right hand and XI to XX down his left; The World's stands at the
 * foot, facing him. A flight of steps at the far end leads down into nothing. Each seat's card name floats at the table's edge
 * (drawn by the client, see client.GrayFogClient).
 * Invisible walls keep everyone from stepping off into the fog.
 */
public final class FogPalace {
    /** Raised whenever the palace changes, so worlds rebuild it once. */
    static final int VERSION = 3;
    /** The table's two ends (z); The Fool's dais is beyond the head, The World's chair just past the foot. */
    static final int TABLE_HEAD = -11, TABLE_FOOT = 12;
    public static final int FLOOR = 79, HALF_W = 12, HALF_L = 22;

    /** A card's chair: where it stands, which way it faces (towards the table), and where the sitter appears. */
    public record Seat(int arcana, BlockPos chair, Direction facing) {
        public Vec3 stand() {
            return Vec3.atBottomCenterOf(chair).add(0, 0.6, 0);
        }

        public float yaw() {
            return facing.toYRot();
        }

        /** The table block in front of the chair. */
        public BlockPos table() {
            return arcana == GrayFog.FOOL ? chair.relative(facing, 2).below() : chair.relative(facing);
        }
    }

    private FogPalace() {}

    /** The card that sits at the foot of the table, facing The Fool: the last, The World. */
    public static final int WORLD = 21;
    /** How many seats run down each side of the table. */
    static final int PER_SIDE = 10;

    /**
     * The seats in the order of the cards. The Fool (0) at the head on the dais; I to X down The Fool's
     * right hand (the west side), XI to XX down his left (the east side), each counting away from him; and
     * The World (XXI) at the foot, facing him down the length of the table.
     */
    public static Seat seat(int arcana) {
        int a = Math.floorMod(arcana, Divination.ARCANA.length);
        if (a == GrayFog.FOOL) {
            return new Seat(a, new BlockPos(0, FLOOR + 2, -13), Direction.SOUTH);
        }
        if (a == WORLD) {
            return new Seat(a, new BlockPos(0, FLOOR + 1, TABLE_FOOT + 1), Direction.NORTH);
        }
        boolean right = a <= PER_SIDE;
        int z = TABLE_HEAD + 2 + 2 * ((right ? a : a - PER_SIDE) - 1);
        return right ? new Seat(a, new BlockPos(-2, FLOOR + 1, z), Direction.EAST)
                : new Seat(a, new BlockPos(2, FLOOR + 1, z), Direction.WEST);
    }

    static void ensureBuilt(ServerLevel level) {
        FogRoles roles = FogRoles.get(level.getServer());
        if (roles.built >= VERSION) {
            return;
        }
        build(level);
        roles.built = VERSION;
        roles.setDirty();
    }

    private static void set(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    public static void build(ServerLevel level) {
        BlockState air = Blocks.AIR.defaultBlockState();
        // clear the space (a rebuild) and lay the floor
        for (int x = -HALF_W - 2; x <= HALF_W + 2; x++) {
            for (int z = -HALF_L - 2; z <= HALF_L + 10; z++) {
                for (int y = FLOOR - 8; y <= FLOOR + 18; y++) {
                    set(level, x, y, z, air);
                }
            }
        }
        for (int x = -HALF_W; x <= HALF_W; x++) {
            for (int z = -HALF_L; z <= HALF_L; z++) {
                boolean rim = Math.abs(x) == HALF_W || Math.abs(z) == HALF_L;
                boolean runner = Math.abs(x) <= 2 && z >= -12 && z <= 13;
                boolean line = Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0;
                BlockState s = rim ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : runner && Math.abs(x) == 2 ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() // teal lines along the table
                        : runner ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0 ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState()
                        : line ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                        : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                set(level, x, FLOOR, z, s);
                // a tapering underside, so the hall reads as a floating slab from the edge
                int depth = 1 + Math.min(4, Math.min(HALF_W - Math.abs(x), HALF_L - Math.abs(z)) / 2);
                for (int d = 1; d <= depth; d++) {
                    set(level, x, FLOOR - d, z, Blocks.DEEPSLATE.defaultBlockState());
                }
            }
        }
        // the dais at the head
        for (int x = -2; x <= 2; x++) {
            for (int z = -16; z <= -12; z++) {
                set(level, x, FLOOR + 1, z, z == -12 ? Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        // candle posts either side of The Fool's seat
        for (int side = -1; side <= 1; side += 2) {
            set(level, side * 2, FLOOR + 2, -13, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
            set(level, side * 2, FLOOR + 3, -13, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
            set(level, side * 2, FLOOR + 4, -13, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true));
        }
        // the long bronze table, with candles down its middle
        for (int z = TABLE_HEAD; z <= TABLE_FOOT; z++) {
            for (int x = -1; x <= 1; x++) {
                set(level, x, FLOOR + 1, z, GrayFog.BRONZE_TABLE.get().defaultBlockState());
            }
            if (Math.floorMod(z + 10, 4) == 0) {
                set(level, 0, FLOOR + 2, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            }
        }
        // the chairs
        for (int a = 0; a < Divination.ARCANA.length; a++) {
            Seat s = seat(a);
            level.setBlock(s.chair(), GrayFog.HIGH_CHAIR.get().defaultBlockState().setValue(HighChairBlock.FACING, s.facing()), 2);
        }
        // pillars down both sides, ribbed beams across, arches between
        for (int side = -1; side <= 1; side += 2) {
            int x = side * 9;
            for (int z = -18; z <= 18; z += 6) {
                set(level, x, FLOOR + 1, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                for (int y = FLOOR + 2; y <= FLOOR + 13; y++) {
                    boolean band = y == FLOOR + 2 || y == FLOOR + 12;
                    set(level, x, y, z, band ? Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                }
                set(level, x, FLOOR + 14, z, Blocks.CHISELED_DEEPSLATE.defaultBlockState());
                for (int bx = -9; bx <= 9; bx++) {
                    set(level, bx, FLOOR + 15, z, Blocks.DEEPSLATE_TILES.defaultBlockState());
                }
                if (z < 18) {
                    set(level, x, FLOOR + 14, z + 1, stair(Direction.NORTH));
                    set(level, x, FLOOR + 14, z + 5, stair(Direction.SOUTH));
                    for (int bz = z + 1; bz <= z + 5; bz++) {
                        set(level, x, FLOOR + 15, bz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                    }
                }
            }
        }
        // the great round window behind The Fool
        int cy = FLOOR + 9, cz = -20;
        for (int x = -7; x <= 7; x++) {
            for (int y = cy - 7; y <= cy + 7; y++) {
                double r = Math.sqrt(x * x + (y - cy) * (y - cy));
                if (r > 7.0) {
                    continue;
                }
                BlockState s = r > 5.9 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState()
                        : (x == 0 || y == cy) && r < 5.0 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : r < 1.5 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : Blocks.CYAN_STAINED_GLASS.defaultBlockState();
                set(level, x, y, cz, s);
            }
        }
        // steps down into the fog at the far end
        for (int step = 0; step < 7; step++) {
            for (int x = -3; x <= 3; x++) {
                set(level, x, FLOOR - step, HALF_L + 1 + step, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            }
        }
        // soft unseen light over the hall (the space itself is dim)
        for (int x = -6; x <= 6; x += 6) {
            for (int z = -18; z <= 18; z += 6) {
                set(level, x, FLOOR + 6, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 9));
            }
        }
        // invisible walls at the edges
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        for (int y = FLOOR + 1; y <= FLOOR + 5; y++) {
            for (int x = -HALF_W - 1; x <= HALF_W + 1; x++) {
                set(level, x, y, -HALF_L - 1, barrier);
                if (Math.abs(x) > 3) {
                    set(level, x, y, HALF_L + 1, barrier);
                }
            }
            for (int z = -HALF_L - 1; z <= HALF_L + 1; z++) {
                set(level, -HALF_W - 1, y, z, barrier);
                set(level, HALF_W + 1, y, z, barrier);
            }
        }
        for (int step = 0; step < 8; step++) {
            for (int y = FLOOR - step + 1; y <= FLOOR + 5; y++) {
                set(level, -4, y, HALF_L + 1 + step, barrier);
                set(level, 4, y, HALF_L + 1 + step, barrier);
                if (step == 7) {
                    for (int x = -3; x <= 3; x++) {
                        set(level, x, y, HALF_L + 1 + step, barrier);
                    }
                }
            }
        }
    }

    /** Where a card's name floats: over the table's edge in front of its seat (drawn by the client). */
    public static Vec3 placard(int arcana) {
        Seat s = seat(arcana);
        return Vec3.atBottomCenterOf(s.table()).add(0, 1.2, 0).subtract(Vec3.atLowerCornerOf(s.facing().getNormal()).scale(0.3));
    }

    private static BlockState stair(Direction facing) {
        return Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, Half.TOP);
    }

}
