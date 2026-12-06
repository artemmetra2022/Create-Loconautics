package com.lycoris.loconautics.content.railway;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Purely decorative building blocks for railway infrastructure: the platform a
 * station stands on, the ballast and sleepers a track is laid on, and the
 * lining of a tunnel.
 *
 * None of these have a block entity. They are meant to be cheap enough to place
 * by the thousand, which is what building a station actually looks like.
 */
public final class RailwayBlocks {

    private RailwayBlocks() {
    }

    private static BlockBehaviour.Properties concrete() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(2.0f, 6.0f)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops();
    }

    public static final DeferredHolder<Block, Block> PLATFORM =
            LoconauticsRegistries.BLOCKS.register("platform", () -> new Block(concrete()));

    public static final DeferredHolder<Block, SlabBlock> PLATFORM_SLAB =
            LoconauticsRegistries.BLOCKS.register("platform_slab", () -> new SlabBlock(concrete()));

    public static final DeferredHolder<Block, PlatformStairsBlock> PLATFORM_STAIRS =
            LoconauticsRegistries.BLOCKS.register("platform_stairs",
                    () -> new PlatformStairsBlock(concrete()));

    /** Coping stone for the platform edge: the safety line lives on this block. */
    public static final DeferredHolder<Block, PlatformEdgeBlock> PLATFORM_EDGE =
            LoconauticsRegistries.BLOCKS.register("platform_edge", () -> new PlatformEdgeBlock(concrete()));

    public static final DeferredHolder<Block, Block> BALLAST =
            LoconauticsRegistries.BLOCKS.register("ballast", () -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(0.9f, 2.5f)
                            .sound(SoundType.GRAVEL)
                            .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, SleeperBlock> SLEEPER =
            LoconauticsRegistries.BLOCKS.register("sleeper", () -> new SleeperBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(1.2f, 2.0f)
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .ignitedByLava()));

    public static final DeferredHolder<Block, Block> TUNNEL_LINING =
            LoconauticsRegistries.BLOCKS.register("tunnel_lining", () -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .strength(3.5f, 9.0f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()));

    // --- station furniture -------------------------------------------------
    public static final DeferredHolder<Block, StationBenchBlock> STATION_BENCH =
            LoconauticsRegistries.BLOCKS.register("station_bench", () -> new StationBenchBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(1.5f, 3.0f)
                            .sound(SoundType.WOOD)
                            .noOcclusion()));

    public static final DeferredHolder<Block, StationClockBlock> STATION_CLOCK =
            LoconauticsRegistries.BLOCKS.register("station_clock", () -> new StationClockBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(1.0f, 2.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    public static final DeferredHolder<Block, WallBlock> PLATFORM_RAILING =
            LoconauticsRegistries.BLOCKS.register("platform_railing", () -> new WallBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f, 5.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    public static final DeferredHolder<Block, WallBlock> RETAINING_WALL =
            LoconauticsRegistries.BLOCKS.register("retaining_wall", () -> new WallBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(3.0f, 7.5f)
                            .sound(SoundType.STONE)
                            .requiresCorrectToolForDrops()));

    public static final DeferredHolder<Block, WaterCraneBlock> WATER_CRANE =
            LoconauticsRegistries.BLOCKS.register("water_crane", () -> new WaterCraneBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    // --- level crossing ----------------------------------------------------
    public static final DeferredHolder<Block, Block> LEVEL_CROSSING =
            LoconauticsRegistries.BLOCKS.register("level_crossing", () -> new Block(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(1.5f, 3.0f)
                            .sound(SoundType.STONE)));

    /** Redstone lowers the arm; a lever or a track circuit can drive it. */
    public static final DeferredHolder<Block, CrossingBarrierBlock> CROSSING_BARRIER =
            LoconauticsRegistries.BLOCKS.register("crossing_barrier", () -> new CrossingBarrierBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f, 4.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()));

    public static final DeferredHolder<Item, BlockItem> PLATFORM_ITEM = item("platform", PLATFORM);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_SLAB_ITEM = item("platform_slab", PLATFORM_SLAB);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_STAIRS_ITEM =
            item("platform_stairs", PLATFORM_STAIRS);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_EDGE_ITEM = item("platform_edge", PLATFORM_EDGE);
    public static final DeferredHolder<Item, BlockItem> BALLAST_ITEM = item("ballast", BALLAST);
    public static final DeferredHolder<Item, BlockItem> SLEEPER_ITEM = item("sleeper", SLEEPER);
    public static final DeferredHolder<Item, BlockItem> TUNNEL_LINING_ITEM =
            item("tunnel_lining", TUNNEL_LINING);
    public static final DeferredHolder<Item, BlockItem> STATION_BENCH_ITEM =
            item("station_bench", STATION_BENCH);
    public static final DeferredHolder<Item, BlockItem> STATION_CLOCK_ITEM =
            item("station_clock", STATION_CLOCK);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_RAILING_ITEM =
            item("platform_railing", PLATFORM_RAILING);
    public static final DeferredHolder<Item, BlockItem> RETAINING_WALL_ITEM =
            item("retaining_wall", RETAINING_WALL);
    public static final DeferredHolder<Item, BlockItem> WATER_CRANE_ITEM =
            item("water_crane", WATER_CRANE);
    public static final DeferredHolder<Item, BlockItem> LEVEL_CROSSING_ITEM =
            item("level_crossing", LEVEL_CROSSING);
    public static final DeferredHolder<Item, BlockItem> CROSSING_BARRIER_ITEM =
            item("crossing_barrier", CROSSING_BARRIER);

    private static DeferredHolder<Item, BlockItem> item(String name,
                                                        DeferredHolder<Block, ? extends Block> block) {
        return LoconauticsRegistries.ITEMS.register(name,
                () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void init() {
    }
}
