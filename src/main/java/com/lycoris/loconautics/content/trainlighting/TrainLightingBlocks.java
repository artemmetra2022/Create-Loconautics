package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Registration for independent train lighting modules and their vertical mounting rail. */
public final class TrainLightingBlocks {
    private static final Block.Properties LAMP_PROPERTIES = Block.Properties.of()
            .mapColor(MapColor.METAL).strength(2.0f).sound(SoundType.METAL)
            .noOcclusion().lightLevel(state -> state.getValue(TrainLightBlock.LIT) ? 15 : 0);

    public static final DeferredHolder<Block, TrainLightBlock> HEADLIGHT =
            LoconauticsRegistries.BLOCKS.register("train_headlight",
                    () -> new TrainLightBlock(LAMP_PROPERTIES, false));
    public static final DeferredHolder<Item, BlockItem> HEADLIGHT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_headlight",
                    () -> new BlockItem(HEADLIGHT.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Block, TrainLightBlock> MARKER_LIGHT =
            LoconauticsRegistries.BLOCKS.register("train_marker_light",
                    () -> new TrainLightBlock(LAMP_PROPERTIES, true));
    public static final DeferredHolder<Item, BlockItem> MARKER_LIGHT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_marker_light",
                    () -> new BlockItem(MARKER_LIGHT.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Block, TrainLightMountBlock> MOUNT =
            LoconauticsRegistries.BLOCKS.register("train_light_mount",
                    () -> new TrainLightMountBlock(Block.Properties.of()
                            .mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<Item, BlockItem> MOUNT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_light_mount",
                    () -> new BlockItem(MOUNT.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrainLightBlockEntity>>
            TRAIN_LIGHT_BE = LoconauticsRegistries.BLOCK_ENTITIES.register("train_light", () ->
            BlockEntityType.Builder.of(TrainLightingBlocks::createTrainLightBE,
                    HEADLIGHT.get(), MARKER_LIGHT.get()).build(null));

    private static TrainLightBlockEntity createTrainLightBE(net.minecraft.core.BlockPos pos,
                                                             net.minecraft.world.level.block.state.BlockState state) {
        return new TrainLightBlockEntity(TRAIN_LIGHT_BE.get(), pos, state);
    }

    private TrainLightingBlocks() {}

    public static void init() {
        // Force class initialization before registry freeze.
    }
}
