package com.lycoris.loconautics.content.railway;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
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

    public static final DeferredHolder<Item, BlockItem> PLATFORM_ITEM = item("platform", PLATFORM);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_SLAB_ITEM = item("platform_slab", PLATFORM_SLAB);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_STAIRS_ITEM =
            item("platform_stairs", PLATFORM_STAIRS);
    public static final DeferredHolder<Item, BlockItem> PLATFORM_EDGE_ITEM = item("platform_edge", PLATFORM_EDGE);
    public static final DeferredHolder<Item, BlockItem> BALLAST_ITEM = item("ballast", BALLAST);
    public static final DeferredHolder<Item, BlockItem> SLEEPER_ITEM = item("sleeper", SLEEPER);
    public static final DeferredHolder<Item, BlockItem> TUNNEL_LINING_ITEM =
            item("tunnel_lining", TUNNEL_LINING);

    private static DeferredHolder<Item, BlockItem> item(String name,
                                                        DeferredHolder<Block, ? extends Block> block) {
        return LoconauticsRegistries.ITEMS.register(name,
                () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void init() {
    }
}
