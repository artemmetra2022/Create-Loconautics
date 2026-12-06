package com.lycoris.loconautics.content.power;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class PowerBlocks {

    private PowerBlocks() {
    }

    public static final DeferredHolder<net.minecraft.world.level.block.Block, CatenarySubstationBlock> SUBSTATION =
            LoconauticsRegistries.BLOCKS.register("catenary_substation", () -> new CatenarySubstationBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> SUBSTATION_ITEM =
            LoconauticsRegistries.ITEMS.register("catenary_substation", () ->
                    new BlockItem(SUBSTATION.get(), new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CatenarySubstationBlockEntity>>
            SUBSTATION_BE = LoconauticsRegistries.BLOCK_ENTITIES.register("catenary_substation", () ->
            BlockEntityType.Builder.of(
                    (pos, state) -> new CatenarySubstationBlockEntity(PowerBlocks.SUBSTATION_BE.get(), pos, state),
                    SUBSTATION.get()
            ).build(null));

    public static final DeferredHolder<net.minecraft.world.level.block.Block, CatenarySectionInsulatorBlock>
            SECTION_INSULATOR = LoconauticsRegistries.BLOCKS.register("catenary_section_insulator",
            () -> new CatenarySectionInsulatorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.TERRACOTTA_ORANGE)
                            .strength(1.2f)
                            .sound(SoundType.GLASS)
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, SectionInsulatorItem> SECTION_INSULATOR_ITEM =
            LoconauticsRegistries.ITEMS.register("catenary_section_insulator", () ->
                    new SectionInsulatorItem(SECTION_INSULATOR.get(), new Item.Properties().stacksTo(16)));

    public static void init() {
    }
}
