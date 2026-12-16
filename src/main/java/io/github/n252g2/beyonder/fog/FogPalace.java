package io.github.n252g2.beyonder.fog;

import io.github.n252g2.beyonder.pathway.seer.Divination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * The palace above the gray fog, built once in its own dimension: a long hall of pale tuff open to the
 * mist, ringed by ribbed pillars, with the long bronze table down its middle and a high-backed chair for
 * every card. The Fool's stands on a dais at the head, under a great round window; a flight of steps at
 * the far end leads down into nothing. Each seat has its card's name floating at the table's edge.
 * Invisible walls keep everyone from stepping off into the fog.
 */
public final class FogPalace {
    /** Raised whenever the palace changes, so worlds rebuild it once. */
    static final int VERSION = 1;
    public static final int FLOOR = 79, HALF_W = 12, HALF_L = 22;
    private static final String TAG = "beyonder_fog_palace";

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

    /** The Fool at the head on the dais; the rest down both sides, odd cards on the west, even on the east. */
    public static Seat seat(int arcana) {
        int a = Math.floorMod(arcana, Divination.ARCANA.length);
        if (a == GrayFog.FOOL) {
            return new Seat(a, new BlockPos(0, FLOOR + 2, -13), Direction.SOUTH);
        }
        int z = -9 + 2 * ((a - 1) / 2);
        return a % 2 == 1 ? new Seat(a, new BlockPos(-2, FLOOR + 1, z), Direction.EAST)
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
                BlockState s = rim ? Blocks.CHISELED_TUFF_BRICKS.defaultBlockState()
                        : runner ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0) ? Blocks.TUFF_BRICKS.defaultBlockState()
                        : Blocks.POLISHED_TUFF.defaultBlockState();
                set(level, x, FLOOR, z, s);
                // a tapering underside, so the hall reads as a floating slab from the edge
                int depth = 1 + Math.min(4, Math.min(HALF_W - Math.abs(x), HALF_L - Math.abs(z)) / 2);
                for (int d = 1; d <= depth; d++) {
                    set(level, x, FLOOR - d, z, Blocks.TUFF.defaultBlockState());
                }
            }
        }
        // the dais at the head
        for (int x = -2; x <= 2; x++) {
            for (int z = -16; z <= -12; z++) {
                set(level, x, FLOOR + 1, z, z == -12 ? Blocks.TUFF_BRICK_SLAB.defaultBlockState() : Blocks.POLISHED_TUFF.defaultBlockState());
            }
        }
        // the long bronze table, with candles down its middle
        for (int z = -11; z <= 12; z++) {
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
                set(level, x, FLOOR + 1, z, Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());
                for (int y = FLOOR + 2; y <= FLOOR + 13; y++) {
                    set(level, x, y, z, Blocks.POLISHED_TUFF.defaultBlockState());
                }
                set(level, x, FLOOR + 14, z, Blocks.CHISELED_TUFF.defaultBlockState());
                for (int bx = -9; bx <= 9; bx++) {
                    set(level, bx, FLOOR + 15, z, Blocks.TUFF_BRICKS.defaultBlockState());
                }
                if (z < 18) {
                    set(level, x, FLOOR + 14, z + 1, stair(Direction.NORTH));
                    set(level, x, FLOOR + 14, z + 5, stair(Direction.SOUTH));
                    for (int bz = z + 1; bz <= z + 5; bz++) {
                        set(level, x, FLOOR + 15, bz, Blocks.TUFF_BRICKS.defaultBlockState());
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
                BlockState s = r > 5.9 ? Blocks.CHISELED_TUFF_BRICKS.defaultBlockState()
                        : (x == 0 || y == cy) && r < 5.0 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : r < 1.5 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : Blocks.GRAY_STAINED_GLASS.defaultBlockState();
                set(level, x, y, cz, s);
            }
        }
        // steps down into the fog at the far end
        for (int step = 0; step < 7; step++) {
            for (int x = -3; x <= 3; x++) {
                set(level, x, FLOOR - step, HALF_L + 1 + step, Blocks.TUFF_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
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
        placards(level);
    }

    private static BlockState stair(Direction facing) {
        return Blocks.TUFF_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, Half.TOP);
    }

    /** Each card's numeral and name, floating over the table's edge in front of its seat. */
    private static void placards(ServerLevel level) {
        level.getEntities(EntityType.TEXT_DISPLAY, e -> e.getTags().contains(TAG)).forEach(e -> e.discard());
        String[] numerals = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV",
                "XV", "XVI", "XVII", "XVIII", "XIX", "XX", "XXI"};
        for (int a = 0; a < Divination.ARCANA.length; a++) {
            Seat s = seat(a);
            Display.TextDisplay d = EntityType.TEXT_DISPLAY.create(level);
            if (d == null) {
                continue;
            }
            Component text = Component.literal(numerals[a] + "  ").withColor(0xC8A060)
                    .append(GrayFog.card(a).copy().withColor(0xE8D8B0));
            CompoundTag t = new CompoundTag();
            t.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
            t.putString("billboard", "vertical");
            t.putInt("background", 0);
            t.putBoolean("shadow", true);
            t.putInt("line_width", 200);
            CompoundTag tr = new CompoundTag();
            tr.put("translation", floats(0, 0, 0));
            tr.put("left_rotation", floats(0, 0, 0, 1));
            tr.put("right_rotation", floats(0, 0, 0, 1));
            tr.put("scale", floats(0.5F, 0.5F, 0.5F));
            t.put("transformation", tr);
            d.load(t);
            BlockPos table = s.table();
            Vec3 at = Vec3.atBottomCenterOf(table).add(0, 1.15, 0).subtract(Vec3.atLowerCornerOf(s.facing().getNormal()).scale(0.3));
            d.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
            d.addTag(TAG);
            level.addFreshEntity(d);
        }
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float v : values) {
            list.add(FloatTag.valueOf(v));
        }
        return list;
    }
}
