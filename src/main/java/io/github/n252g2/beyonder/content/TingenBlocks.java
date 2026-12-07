package io.github.n252g2.beyonder.content;

import io.github.n252g2.beyonder.Beyonder;
import io.github.n252g2.beyonder.block.ApothecaryBenchBlock;
import io.github.n252g2.beyonder.block.ChimneyBlock;
import io.github.n252g2.beyonder.block.GasLampBlock;
import io.github.n252g2.beyonder.block.LampPostBlock;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The hand-made Tingen blocks: street furniture (gas lamp, lamp post, chimney, lit window), the first
 * street stones, slate roofs, plaster, railings and the Apothecary Bench. The generated city block
 * set is {@link CityBlocks}. Each block's item is registered beside it.
 */
public final class TingenBlocks {
    private TingenBlocks() {}

    // ------------------------------------------------------------------ street furniture

    public static final DeferredBlock<GasLampBlock> GAS_LAMP = Beyonder.BLOCKS.registerBlock("gas_lamp", GasLampBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 6.0F).sound(SoundType.LANTERN)
                    .lightLevel(state -> 15).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredBlock<LampPostBlock> LAMP_POST = Beyonder.BLOCKS.registerBlock("lamp_post", LampPostBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 6.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops());
    /** A window with the lamps lit behind it. */
    public static final DeferredBlock<Block> LIT_WINDOW = Beyonder.BLOCKS.registerSimpleBlock("lit_window",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.6F).sound(SoundType.GLASS)
                    .lightLevel(state -> 11));
    /** A chimney pot that smokes. */
    public static final DeferredBlock<ChimneyBlock> CHIMNEY = Beyonder.BLOCKS.registerBlock("chimney", ChimneyBlock::new,
            stone(MapColor.TERRACOTTA_BROWN, SoundType.STONE));

    // ------------------------------------------------------------------ street stones

    public static final DeferredBlock<Block> TINGEN_COBBLES = Beyonder.BLOCKS.registerSimpleBlock("tingen_cobbles",
            stone(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<StairBlock> TINGEN_COBBLE_STAIRS = Beyonder.BLOCKS.registerBlock("tingen_cobble_stairs",
            p -> new StairBlock(TINGEN_COBBLES.get().defaultBlockState(), p), stone(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<SlabBlock> TINGEN_COBBLE_SLAB = Beyonder.BLOCKS.registerBlock("tingen_cobble_slab",
            SlabBlock::new, stone(MapColor.STONE, SoundType.STONE));
    public static final DeferredBlock<WallBlock> TINGEN_COBBLE_WALL = Beyonder.BLOCKS.registerBlock("tingen_cobble_wall",
            WallBlock::new, stone(MapColor.STONE, SoundType.STONE).forceSolidOn());

    public static final DeferredBlock<Block> SOOT_BRICKS = Beyonder.BLOCKS.registerSimpleBlock("soot_bricks",
            stone(MapColor.TERRACOTTA_BROWN, SoundType.STONE));
    public static final DeferredBlock<StairBlock> SOOT_BRICK_STAIRS = Beyonder.BLOCKS.registerBlock("soot_brick_stairs",
            p -> new StairBlock(SOOT_BRICKS.get().defaultBlockState(), p), stone(MapColor.TERRACOTTA_BROWN, SoundType.STONE));
    public static final DeferredBlock<SlabBlock> SOOT_BRICK_SLAB = Beyonder.BLOCKS.registerBlock("soot_brick_slab",
            SlabBlock::new, stone(MapColor.TERRACOTTA_BROWN, SoundType.STONE));
    public static final DeferredBlock<WallBlock> SOOT_BRICK_WALL = Beyonder.BLOCKS.registerBlock("soot_brick_wall",
            WallBlock::new, stone(MapColor.TERRACOTTA_BROWN, SoundType.STONE).forceSolidOn());

    // ------------------------------------------------------------------ roofs, plaster, railings

    public static final DeferredBlock<Block> SLATE_ROOF_TILES = Beyonder.BLOCKS.registerSimpleBlock("slate_roof_tiles",
            stone(MapColor.COLOR_GRAY, SoundType.DEEPSLATE_TILES));
    public static final DeferredBlock<StairBlock> SLATE_ROOF_STAIRS = Beyonder.BLOCKS.registerBlock("slate_roof_stairs",
            p -> new StairBlock(SLATE_ROOF_TILES.get().defaultBlockState(), p), stone(MapColor.COLOR_GRAY, SoundType.DEEPSLATE_TILES));
    public static final DeferredBlock<SlabBlock> SLATE_ROOF_SLAB = Beyonder.BLOCKS.registerBlock("slate_roof_slab",
            SlabBlock::new, stone(MapColor.COLOR_GRAY, SoundType.DEEPSLATE_TILES));
    public static final DeferredBlock<Block> WHITEWASHED_PLASTER = Beyonder.BLOCKS.registerSimpleBlock("whitewashed_plaster",
            stone(MapColor.TERRACOTTA_WHITE, SoundType.CALCITE));
    public static final DeferredBlock<Block> TIMBER_PLASTER = Beyonder.BLOCKS.registerSimpleBlock("timber_plaster",
            stone(MapColor.TERRACOTTA_WHITE, SoundType.CALCITE));
    public static final DeferredBlock<IronBarsBlock> IRON_RAILING = Beyonder.BLOCKS.registerBlock("iron_railing",
            IronBarsBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(5.0F, 6.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());

    // ------------------------------------------------------------------ work benches

    public static final DeferredBlock<ApothecaryBenchBlock> APOTHECARY_BENCH = Beyonder.BLOCKS.registerBlock(
            "apothecary_bench", ApothecaryBenchBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)
                    .noOcclusion().lightLevel(state -> 6));

    // ------------------------------------------------------------------ their items, in creative-tab order

    public static final DeferredItem<BlockItem> GAS_LAMP_ITEM = item(GAS_LAMP);
    public static final DeferredItem<BlockItem> LAMP_POST_ITEM = item(LAMP_POST);
    public static final DeferredItem<BlockItem> TINGEN_COBBLES_ITEM = item(TINGEN_COBBLES);
    public static final DeferredItem<BlockItem> SOOT_BRICKS_ITEM = item(SOOT_BRICKS);
    public static final DeferredItem<BlockItem> TINGEN_COBBLE_STAIRS_ITEM = item(TINGEN_COBBLE_STAIRS);
    public static final DeferredItem<BlockItem> TINGEN_COBBLE_SLAB_ITEM = item(TINGEN_COBBLE_SLAB);
    public static final DeferredItem<BlockItem> TINGEN_COBBLE_WALL_ITEM = item(TINGEN_COBBLE_WALL);
    public static final DeferredItem<BlockItem> SOOT_BRICK_STAIRS_ITEM = item(SOOT_BRICK_STAIRS);
    public static final DeferredItem<BlockItem> SOOT_BRICK_SLAB_ITEM = item(SOOT_BRICK_SLAB);
    public static final DeferredItem<BlockItem> SOOT_BRICK_WALL_ITEM = item(SOOT_BRICK_WALL);
    public static final DeferredItem<BlockItem> LIT_WINDOW_ITEM = item(LIT_WINDOW);
    public static final DeferredItem<BlockItem> CHIMNEY_ITEM = item(CHIMNEY);
    public static final DeferredItem<BlockItem> SLATE_ROOF_TILES_ITEM = item(SLATE_ROOF_TILES);
    public static final DeferredItem<BlockItem> SLATE_ROOF_STAIRS_ITEM = item(SLATE_ROOF_STAIRS);
    public static final DeferredItem<BlockItem> SLATE_ROOF_SLAB_ITEM = item(SLATE_ROOF_SLAB);
    public static final DeferredItem<BlockItem> WHITEWASHED_PLASTER_ITEM = item(WHITEWASHED_PLASTER);
    public static final DeferredItem<BlockItem> TIMBER_PLASTER_ITEM = item(TIMBER_PLASTER);
    public static final DeferredItem<BlockItem> IRON_RAILING_ITEM = item(IRON_RAILING);
    public static final DeferredItem<BlockItem> APOTHECARY_BENCH_ITEM = item(APOTHECARY_BENCH);

    public static List<DeferredItem<BlockItem>> tabItems() {
        return List.of(GAS_LAMP_ITEM, LAMP_POST_ITEM, LIT_WINDOW_ITEM, CHIMNEY_ITEM,
                TINGEN_COBBLES_ITEM, TINGEN_COBBLE_STAIRS_ITEM, TINGEN_COBBLE_SLAB_ITEM, TINGEN_COBBLE_WALL_ITEM,
                SOOT_BRICKS_ITEM, SOOT_BRICK_STAIRS_ITEM, SOOT_BRICK_SLAB_ITEM, SOOT_BRICK_WALL_ITEM,
                SLATE_ROOF_TILES_ITEM, SLATE_ROOF_STAIRS_ITEM, SLATE_ROOF_SLAB_ITEM,
                WHITEWASHED_PLASTER_ITEM, TIMBER_PLASTER_ITEM, IRON_RAILING_ITEM, APOTHECARY_BENCH_ITEM);
    }

    /** Loads this class so its entries join the registers before they fire. */
    public static void init() {}

    private static <B extends Block> DeferredItem<BlockItem> item(DeferredBlock<B> block) {
        return Beyonder.ITEMS.registerSimpleBlockItem(block);
    }

    static BlockBehaviour.Properties stone(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(2.0F, 6.0F)
                .sound(sound)
                .requiresCorrectToolForDrops();
    }
}
