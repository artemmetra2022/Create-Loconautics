package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Registration for the locomotive lighting plate, the lamps that fit it and its block entity. */
public final class TrainLightingBlocks {
    private static final Block.Properties PLATE_PROPERTIES = Block.Properties.of()
            .mapColor(MapColor.METAL).strength(2.0f).sound(SoundType.METAL)
            .noOcclusion().lightLevel(state -> state.getValue(TrainLightBlock.LIT) ? 15 : 0);

    public static final DeferredHolder<Block, TrainLightBlock> TRAIN_LIGHT =
            LoconauticsRegistries.BLOCKS.register("train_light",
                    () -> new TrainLightBlock(PLATE_PROPERTIES));

    public static final DeferredHolder<Item, LampItem> HEADLIGHT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_headlight",
                    () -> new LampItem(TRAIN_LIGHT.get(), new Item.Properties().stacksTo(16),
                            TrainLightBlockEntity.Lamp.HEADLIGHT,
                            "block.loconautics.train_headlight"));

    public static final DeferredHolder<Item, LampItem> MARKER_LIGHT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_marker_light",
                    () -> new LampItem(TRAIN_LIGHT.get(), new Item.Properties().stacksTo(16),
                            TrainLightBlockEntity.Lamp.WHITE_MARKER,
                            "block.loconautics.train_marker_light"));

    public static final DeferredHolder<Block, TrainLightMountBlock> MOUNT =
            LoconauticsRegistries.BLOCKS.register("train_light_mount",
                    () -> new TrainLightMountBlock(Block.Properties.of()
                            .mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL).noOcclusion()));

    public static final DeferredHolder<Item, BlockItem> MOUNT_ITEM =
            LoconauticsRegistries.ITEMS.register("train_light_mount",
                    () -> new BlockItem(MOUNT.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrainLightBlockEntity>>
            TRAIN_LIGHT_BE = LoconauticsRegistries.BLOCK_ENTITIES.register("train_light", () ->
            BlockEntityType.Builder.of(TrainLightingBlocks::createTrainLightBE, TRAIN_LIGHT.get())
                    .build(null));

    private static TrainLightBlockEntity createTrainLightBE(BlockPos pos, BlockState state) {
        return new TrainLightBlockEntity(TRAIN_LIGHT_BE.get(), pos, state);
    }

    /** The fitting a held stack would put in a socket, or EMPTY when it is not a lamp. */
    public static TrainLightBlockEntity.Lamp lampFor(ItemStack stack) {
        if (stack.isEmpty()) return TrainLightBlockEntity.Lamp.EMPTY;
        if (stack.is(HEADLIGHT_ITEM.get())) return TrainLightBlockEntity.Lamp.HEADLIGHT;
        if (stack.is(MARKER_LIGHT_ITEM.get())) return TrainLightBlockEntity.Lamp.WHITE_MARKER;
        return TrainLightBlockEntity.Lamp.EMPTY;
    }

    private TrainLightingBlocks() {}

    public static void init() {
        // Force class initialization before registry freeze.
    }

    /**
     * Both lamp items place the same plate. After the plate exists the item slips its
     * fitting into the socket the player was aiming at, so one click both mounts the
     * plate and screws in the lamp.
     */
    public static final class LampItem extends BlockItem {
        private final TrainLightBlockEntity.Lamp lamp;
        private final String descriptionId;

        LampItem(Block block, Item.Properties properties,
                 TrainLightBlockEntity.Lamp lamp, String descriptionId) {
            super(block, properties);
            this.lamp = lamp;
            this.descriptionId = descriptionId;
        }

        @Override
        public String getDescriptionId() {
            return descriptionId;
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            InteractionResult result = super.place(context);
            Level level = context.getLevel();
            if (!result.consumesAction() || level.isClientSide) return result;

            BlockPos placed = context.getClickedPos().relative(context.getClickedFace());
            if (!(level.getBlockEntity(placed) instanceof TrainLightBlockEntity be)) return result;
            if (!be.getBlockState().is(TrainLightingBlocks.TRAIN_LIGHT.get())) return result;

            int socket = TrainLightBlock.socketFromHit(be.getBlockState(), placed,
                    context.getClickLocation());
            be.setLamp(socket, lamp);
            be.setLit(socket, true);
            return result;
        }
    }
}
