package com.lycoris.loconautics.registry;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.content.analogcontroller.AnalogControllerBlockEntity;
import com.lycoris.loconautics.content.analogcontroller.AnalogControllerMenu;
import com.lycoris.loconautics.content.bearingaxle.BearingAxleBlock;
import com.lycoris.loconautics.content.bearingaxle.BearingAxleBlockEntity;
import com.lycoris.loconautics.content.bearingaxle.BearingAxleMenu;
import com.lycoris.loconautics.content.controls.panel.PanelFrequencyMenu;
import com.lycoris.loconautics.content.controls.panelgauge.GaugeMetric;
import com.lycoris.loconautics.content.ghostwheel.GhostWheelBlock;
import com.lycoris.loconautics.content.brakes.HandbrakeBlock;
import com.lycoris.loconautics.content.headstock.CopycatHeadstockBlock;
import com.lycoris.loconautics.content.headstock.CopycatHeadstockBlockEntity;
import com.lycoris.loconautics.content.knuckle.KnuckleBlock;
import com.lycoris.loconautics.content.knuckle.KnuckleBlockEntity;
import com.lycoris.loconautics.content.casingpicker.BogeyChoice;
import com.lycoris.loconautics.content.casingpicker.BogeyItem;
import com.lycoris.loconautics.content.relocator.CreativeTrainRelocatorItem;
import com.lycoris.loconautics.content.screwlink.ScrewLinkBlock;
import com.lycoris.loconautics.content.screwlink.ScrewLinkBlockEntity;
import com.lycoris.loconautics.content.turntablebearing.TurntableBearingBlock;
import com.lycoris.loconautics.content.turntablebearing.TurntableBearingBlockEntity;
import com.lycoris.loconautics.content.turntablebearing.TurntablePlateBlock;
import com.lycoris.loconautics.content.turntablebearing.TurntablePlateBlockEntity;
import com.lycoris.loconautics.content.steelcable.SteelCableItem;
import com.lycoris.loconautics.content.transmission.TransmissionBlock;
import com.lycoris.loconautics.content.transmission.TransmissionBlockEntity;
import com.lycoris.loconautics.content.transmission.TransmissionMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LoconauticsRegistries {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(LoconauticsConstants.MOD_ID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(LoconauticsConstants.MOD_ID);

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,
                    LoconauticsConstants.MOD_ID);

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MENU,
                    LoconauticsConstants.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB,
                    LoconauticsConstants.MOD_ID);

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE,
                    LoconauticsConstants.MOD_ID);

    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.PARTICLE_TYPE,
                    LoconauticsConstants.MOD_ID);

    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,
            net.minecraft.core.particles.ParticleType<com.lycoris.loconautics.content.hose.spray.HoseSprayOptions>>
            HOSE_WATER_SPRAY = PARTICLE_TYPES.register("hose_water_spray",
                    () -> new net.minecraft.core.particles.ParticleType<
                            com.lycoris.loconautics.content.hose.spray.HoseSprayOptions>(false) {
                        @Override
                        public com.mojang.serialization.MapCodec<
                                com.lycoris.loconautics.content.hose.spray.HoseSprayOptions> codec() {
                            return com.lycoris.loconautics.content.hose.spray.HoseSprayOptions.codec(this);
                        }

                        @Override
                        public net.minecraft.network.codec.StreamCodec<
                                ? super net.minecraft.network.RegistryFriendlyByteBuf,
                                com.lycoris.loconautics.content.hose.spray.HoseSprayOptions> streamCodec() {
                            return com.lycoris.loconautics.content.hose.spray.HoseSprayOptions.streamCodec(this);
                        }
                    });

    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>,
            net.minecraft.core.particles.ParticleType<
                    com.lycoris.loconautics.foundation.smoke.SmokeOptions>>
            SMOKE = PARTICLE_TYPES.register("smoke",
                    () -> new net.minecraft.core.particles.ParticleType<
                            com.lycoris.loconautics.foundation.smoke.SmokeOptions>(false) {
                        @Override
                        public com.mojang.serialization.MapCodec<
                                com.lycoris.loconautics.foundation.smoke.SmokeOptions> codec() {
                            return com.lycoris.loconautics.foundation.smoke.SmokeOptions.codec(this);
                        }

                        @Override
                        public net.minecraft.network.codec.StreamCodec<
                                ? super net.minecraft.network.RegistryFriendlyByteBuf,
                                com.lycoris.loconautics.foundation.smoke.SmokeOptions> streamCodec() {
                            return com.lycoris.loconautics.foundation.smoke.SmokeOptions.streamCodec(this);
                        }
                    });

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>>
            TRAIN_BLUEPRINT_ID = DATA_COMPONENTS.register("train_blueprint_id", () ->
                    DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BogeyChoice>>
            BOGEY_CHOICE = DATA_COMPONENTS.register("bogey_choice", () ->
                    DataComponentType.<BogeyChoice>builder()
                            .persistent(BogeyChoice.CODEC)
                            .networkSynchronized(BogeyChoice.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            LOCOMOTIVE_GAUGE_TARGET = DATA_COMPONENTS.register("locomotive_gauge_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            SIGNAL_LAMP_TARGET = DATA_COMPONENTS.register("signal_lamp_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>>
            SIGNAL_LAMP_MODE = DATA_COMPONENTS.register("signal_lamp_mode", () ->
                    DataComponentType.<String>builder()
                            .persistent(com.mojang.serialization.Codec.STRING)
                            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            TURNTABLE_SIGNAL_TARGET = DATA_COMPONENTS.register("turntable_signal_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            VALVE_TARGET = DATA_COMPONENTS.register("valve_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            BUTTON_TARGET = DATA_COMPONENTS.register("button_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            SWITCH_TARGET = DATA_COMPONENTS.register("switch_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            REVERSER_TARGET = DATA_COMPONENTS.register("reverser_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            LEVER_TARGET = DATA_COMPONENTS.register("lever_target", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>>
            BOUND_BLOCK = DATA_COMPONENTS.register("bound_block", () ->
                    DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
                            .persistent(net.minecraft.resources.ResourceLocation.CODEC)
                            .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>>
            STEEL_CABLE_FIRST_CONNECTION = DATA_COMPONENTS.register("steel_cable_first_connection", () ->
                    DataComponentType.<BlockPos>builder()
                            .persistent(BlockPos.CODEC)
                            .networkSynchronized(BlockPos.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>,
            DataComponentType<GaugeMetric>>
            LOCOMOTIVE_GAUGE_METRIC = DATA_COMPONENTS.register("locomotive_gauge_metric", () ->
                    DataComponentType.<GaugeMetric>builder()
                            .persistent(GaugeMetric.CODEC)
                            .networkSynchronized(
                                    GaugeMetric.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnalogControllerBlockEntity>>
            ANALOG_CONTROLLER_BE =
            com.lycoris.loconautics.content.analogcontroller.AnalogControllerBlocks.CONTROLLER_BE;

    public static final DeferredHolder<MenuType<?>, MenuType<AnalogControllerMenu>>
            ANALOG_CONTROLLER_MENU = MENUS.register("analog_controller", () ->
            IMenuTypeExtension.create(LoconauticsRegistries::createAnalogControllerMenu));

    public static final DeferredHolder<Block, BearingAxleBlock> BEARING_AXLE =
            BLOCKS.register("bearing_axle", () -> new BearingAxleBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> BEARING_AXLE_ITEM =
            ITEMS.register("bearing_axle", () ->
                    new BlockItem(BEARING_AXLE.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BearingAxleBlockEntity>>
            BEARING_AXLE_BE = BLOCK_ENTITIES.register("bearing_axle", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createBearingAxleBE, BEARING_AXLE.get())
                    .build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<BearingAxleMenu>>
            BEARING_AXLE_MENU = MENUS.register("bearing_axle", () ->
            IMenuTypeExtension.create(LoconauticsRegistries::createBearingAxleMenu));

    public static final DeferredHolder<MenuType<?>, MenuType<com.lycoris.loconautics.content.boiler.bogey.BoilerBogeyMenu>>
            BOILER_BOGEY_MENU = MENUS.register("boiler_bogey", () ->
            IMenuTypeExtension.create((id, inv, buf) -> new com.lycoris.loconautics.content.boiler.bogey.BoilerBogeyMenu(
                    LoconauticsRegistries.BOILER_BOGEY_MENU.get(), id, inv, buf)));

    public static final DeferredHolder<MenuType<?>, MenuType<PanelFrequencyMenu>>
            PANEL_FREQUENCY_MENU =MENUS.register("panel_frequency", () ->
            IMenuTypeExtension.create(LoconauticsRegistries::createPanelFrequencyMenu));

    public static final DeferredHolder<Block, TurntableBearingBlock> TURNTABLE_BEARING =
            BLOCKS.register("turntable_bearing", () -> new TurntableBearingBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> TURNTABLE_BEARING_ITEM =
            ITEMS.register("turntable_bearing", () ->
                    new BlockItem(TURNTABLE_BEARING.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TurntableBearingBlockEntity>>
            TURNTABLE_BEARING_BE = BLOCK_ENTITIES.register("turntable_bearing", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createTurntableBearingBE, TURNTABLE_BEARING.get())
                    .build(null));

    public static final DeferredHolder<Block, TurntablePlateBlock> TURNTABLE_PLATE =
            BLOCKS.register("turntable_plate", () -> new TurntablePlateBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TurntablePlateBlockEntity>>
            TURNTABLE_PLATE_BE = BLOCK_ENTITIES.register("turntable_plate", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createTurntablePlateBE, TURNTABLE_PLATE.get())
                    .build(null));

    public static final DeferredHolder<Block, KnuckleBlock> KNUCKLE =
            BLOCKS.register("knuckle", () -> new KnuckleBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> KNUCKLE_ITEM =
            ITEMS.register("knuckle", () ->
                    new BlockItem(KNUCKLE.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KnuckleBlockEntity>>
            KNUCKLE_BE = BLOCK_ENTITIES.register("knuckle", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createKnuckleBE, KNUCKLE.get())
                    .build(null));

    public static final DeferredHolder<Block, ScrewLinkBlock> SCREW_LINK =
            BLOCKS.register("screw_link", () -> new ScrewLinkBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> SCREW_LINK_ITEM =
            ITEMS.register("screw_link", () ->
                    new BlockItem(SCREW_LINK.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ScrewLinkBlockEntity>>
            SCREW_LINK_BE = BLOCK_ENTITIES.register("screw_link", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createScrewLinkBE, SCREW_LINK.get())
                    .build(null));

    public static final DeferredHolder<Block, CopycatHeadstockBlock> COPYCAT_HEADSTOCK =
            BLOCKS.register("copycat_headstock", () -> new CopycatHeadstockBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> COPYCAT_HEADSTOCK_ITEM =
            ITEMS.register("copycat_headstock", () ->
                    new BlockItem(COPYCAT_HEADSTOCK.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CopycatHeadstockBlockEntity>>
            COPYCAT_HEADSTOCK_BE = BLOCK_ENTITIES.register("copycat_headstock", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createCopycatHeadstockBE, COPYCAT_HEADSTOCK.get())
                    .build(null));

    public static final DeferredHolder<Block, HandbrakeBlock> HANDBRAKE =
            BLOCKS.register("handbrake", () -> new HandbrakeBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> HANDBRAKE_ITEM =
            ITEMS.register("handbrake", () ->
                    new BlockItem(HANDBRAKE.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.trackswitch.TrackSwitchBlock>
            TRACK_SWITCH = BLOCKS.register("track_switch", () ->
            new com.lycoris.loconautics.content.trackswitch.TrackSwitchBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> TRACK_SWITCH_ITEM =
            ITEMS.register("track_switch", () ->
                    new BlockItem(TRACK_SWITCH.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.RailwaySignalBlock>
            RAIL_SIGNAL = BLOCKS.register("rail_signal", () ->
            new com.lycoris.loconautics.content.railsignal.RailwaySignalBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, com.simibubi.create.content.trains.track.TrackTargetingBlockItem>
            RAIL_SIGNAL_ITEM = ITEMS.register("rail_signal", () ->
            new com.simibubi.create.content.trains.track.TrackTargetingBlockItem(
                    RAIL_SIGNAL.get(), new Item.Properties().stacksTo(64),
                    com.simibubi.create.content.trains.graph.EdgePointType.SIGNAL));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.TallRailwaySignalBlock>
            TALL_RAIL_SIGNAL = BLOCKS.register("tall_rail_signal", () ->
            new com.lycoris.loconautics.content.railsignal.TallRailwaySignalBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.TallSignalTopBlock>
            TALL_RAIL_SIGNAL_TOP = BLOCKS.register("tall_rail_signal_top", () ->
            new com.lycoris.loconautics.content.railsignal.TallSignalTopBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .noLootTable()
            ));

    public static final DeferredHolder<Item, com.simibubi.create.content.trains.track.TrackTargetingBlockItem>
            TALL_RAIL_SIGNAL_ITEM = ITEMS.register("tall_rail_signal", () ->
            new com.simibubi.create.content.trains.track.TrackTargetingBlockItem(
                    TALL_RAIL_SIGNAL.get(), new Item.Properties().stacksTo(64),
                    com.simibubi.create.content.trains.graph.EdgePointType.SIGNAL));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.DwarfSignalBlock>
            DWARF_SIGNAL = BLOCKS.register("dwarf_signal", () ->
            new com.lycoris.loconautics.content.railsignal.DwarfSignalBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, com.simibubi.create.content.trains.track.TrackTargetingBlockItem>
            DWARF_SIGNAL_ITEM = ITEMS.register("dwarf_signal", () ->
            new com.simibubi.create.content.trains.track.TrackTargetingBlockItem(
                    DWARF_SIGNAL.get(), new Item.Properties().stacksTo(64),
                    com.simibubi.create.content.trains.graph.EdgePointType.SIGNAL));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.ShuntingSignalBlock>
            SHUNTING_SIGNAL = BLOCKS.register("shunting_signal", () ->
            new com.lycoris.loconautics.content.railsignal.ShuntingSignalBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, com.simibubi.create.content.trains.track.TrackTargetingBlockItem>
            SHUNTING_SIGNAL_ITEM = ITEMS.register("shunting_signal", () ->
            new com.simibubi.create.content.trains.track.TrackTargetingBlockItem(
                    SHUNTING_SIGNAL.get(), new Item.Properties().stacksTo(64),
                    com.simibubi.create.content.trains.graph.EdgePointType.SIGNAL));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.RouteIndicatorBlock>
            ROUTE_INDICATOR = BLOCKS.register("route_indicator", () ->
            new com.lycoris.loconautics.content.railsignal.RouteIndicatorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(1.5f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(
                                    com.lycoris.loconautics.content.railsignal.RouteIndicatorBlock.LIT) ? 6 : 0)
            ));

    public static final DeferredHolder<Item, BlockItem> ROUTE_INDICATOR_ITEM =
            ITEMS.register("route_indicator", () ->
                    new BlockItem(ROUTE_INDICATOR.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.dispatcher.DispatcherBlock>
            DISPATCHER = BLOCKS.register("dispatcher", () ->
            new com.lycoris.loconautics.content.dispatcher.DispatcherBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> DISPATCHER_ITEM = ITEMS.register("dispatcher", () ->
            new BlockItem(DISPATCHER.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.dispatcher.DispatcherBlock>
            DISPATCHER_SIGNAL_BOX = BLOCKS.register("dispatcher_signal_box", () ->
            new com.lycoris.loconautics.content.dispatcher.DispatcherBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> DISPATCHER_SIGNAL_BOX_ITEM =
            ITEMS.register("dispatcher_signal_box", () ->
                    new BlockItem(DISPATCHER_SIGNAL_BOX.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.dispatcher.TrackCircuitDetectorBlock>
            TRACK_CIRCUIT_DETECTOR = BLOCKS.register("track_circuit_detector", () ->
            new com.lycoris.loconautics.content.dispatcher.TrackCircuitDetectorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> TRACK_CIRCUIT_DETECTOR_ITEM =
            ITEMS.register("track_circuit_detector", () ->
                    new BlockItem(TRACK_CIRCUIT_DETECTOR.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<
            com.lycoris.loconautics.content.dispatcher.TrackCircuitDetectorBlockEntity>>
            TRACK_CIRCUIT_DETECTOR_BE = BLOCK_ENTITIES.register("track_circuit_detector", () ->
            BlockEntityType.Builder.of(
                    com.lycoris.loconautics.content.dispatcher.TrackCircuitDetectorBlockEntity::new,
                    TRACK_CIRCUIT_DETECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<
            com.lycoris.loconautics.content.railsignal.RailwaySignalBlockEntity>>
            RAIL_SIGNAL_BE = BLOCK_ENTITIES.register("rail_signal", () ->
            BlockEntityType.Builder.of(LoconauticsRegistries::createRailSignalBE,
                    RAIL_SIGNAL.get(), TALL_RAIL_SIGNAL.get(), DWARF_SIGNAL.get(), SHUNTING_SIGNAL.get()).build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsignal.SignalRepeaterBlock>
            SIGNAL_REPEATER = BLOCKS.register("signal_repeater", () ->
            new com.lycoris.loconautics.content.railsignal.SignalRepeaterBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, com.simibubi.create.content.trains.track.TrackTargetingBlockItem>
            SIGNAL_REPEATER_ITEM = ITEMS.register("signal_repeater", () ->
            new com.simibubi.create.content.trains.track.TrackTargetingBlockItem(
                    SIGNAL_REPEATER.get(), new Item.Properties().stacksTo(64),
                    com.simibubi.create.content.trains.graph.EdgePointType.SIGNAL));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<
            com.lycoris.loconautics.content.railsignal.SignalRepeaterBlockEntity>>
            SIGNAL_REPEATER_BE = BLOCK_ENTITIES.register("signal_repeater", () ->
            BlockEntityType.Builder.of(LoconauticsRegistries::createSignalRepeaterBE,
                    SIGNAL_REPEATER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.trackswitch.TrackSwitchBlockEntity>>
            TRACK_SWITCH_BE = BLOCK_ENTITIES.register("track_switch", () ->
            BlockEntityType.Builder
                    .of(com.lycoris.loconautics.content.trackswitch.TrackSwitchBlockEntity::new,
                            TRACK_SWITCH.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.retardertrack.RetarderTrackBlock>
            RETARDER_TRACK = BLOCKS.register("retarder_track", () ->
            new com.lycoris.loconautics.content.retardertrack.RetarderTrackBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(0.8f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> RETARDER_TRACK_ITEM =
            ITEMS.register("retarder_track", () ->
                    new com.simibubi.create.content.trains.track.TrackBlockItem(
                            RETARDER_TRACK.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Block, GhostWheelBlock> GHOST_WHEEL =
            BLOCKS.register("ghost_wheel", () -> new GhostWheelBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.NONE)
                            .noOcclusion()
                            .noLootTable()
                            .sound(SoundType.EMPTY)
                            .strength(-1.0F, 3600000.0F)
            ));

    public static final DeferredHolder<Block, TransmissionBlock> TRANSMISSION =
            BLOCKS.register("transmission", () -> new TransmissionBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> TRANSMISSION_ITEM =
            ITEMS.register("transmission", () ->
                    new BlockItem(TRANSMISSION.get(),
                            new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransmissionBlockEntity>>
            TRANSMISSION_BE = BLOCK_ENTITIES.register("transmission", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createTransmissionBE, TRANSMISSION.get())
                    .build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<TransmissionMenu>>
            TRANSMISSION_MENU = MENUS.register("transmission", () ->
            IMenuTypeExtension.create(LoconauticsRegistries::createTransmissionMenu));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.brakes.BrakeControllerBlock>
            BRAKE_CONTROLLER = BLOCKS.register("brake_controller", () ->
            new com.lycoris.loconautics.content.brakes.BrakeControllerBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> BRAKE_CONTROLLER_ITEM =
            ITEMS.register("brake_controller", () ->
                    new BlockItem(BRAKE_CONTROLLER.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.brakes.BrakeControllerBlockEntity>>
            BRAKE_CONTROLLER_BE = BLOCK_ENTITIES.register("brake_controller", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createBrakeControllerBE, BRAKE_CONTROLLER.get())
                    .build(null));

    public static final DeferredHolder<MenuType<?>,
            MenuType<com.lycoris.loconautics.content.brakes.BrakeControllerMenu>>
            BRAKE_CONTROLLER_MENU = MENUS.register("brake_controller", () ->
            IMenuTypeExtension.create(LoconauticsRegistries::createBrakeControllerMenu));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.speedometer.SpeedometerBlock>
            SPEEDOMETER = BLOCKS.register("speedometer", () ->
            new com.lycoris.loconautics.content.speedometer.SpeedometerBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> SPEEDOMETER_ITEM =
            ITEMS.register("speedometer", () ->
                    new BlockItem(SPEEDOMETER.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.speedometer.SpeedometerBlockEntity>>
            SPEEDOMETER_BE = BLOCK_ENTITIES.register("speedometer", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createSpeedometerBE, SPEEDOMETER.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.safety.SafetyBlock>
            SAFETY = BLOCKS.register("safety_unit", () ->
            new com.lycoris.loconautics.content.safety.SafetyBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .requiresCorrectToolForDrops()
                            .lightLevel(state -> state.getValue(
                                    com.lycoris.loconautics.content.safety.SafetyBlock.TRIPPED) ? 7 : 0)
            ));

    public static final DeferredHolder<Item, BlockItem> SAFETY_ITEM =
            ITEMS.register("safety_unit", () ->
                    new BlockItem(SAFETY.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.safety.SafetyBlockEntity>>
            SAFETY_BE = BLOCK_ENTITIES.register("safety_unit", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createSafetyBE, SAFETY.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.typhon.TyphonBlock>
            TYPHON = BLOCKS.register("typhon", () ->
            new com.lycoris.loconautics.content.typhon.TyphonBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> TYPHON_ITEM =
            ITEMS.register("typhon", () ->
                    new BlockItem(TYPHON.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.typhon.TyphonBlockEntity>>
            TYPHON_BE = BLOCK_ENTITIES.register("typhon", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createTyphonBE, TYPHON.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.speedsign.SpeedSignBlock>
            SPEED_SIGN = BLOCKS.register("speed_sign", () ->
            new com.lycoris.loconautics.content.speedsign.SpeedSignBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(2.0f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> SPEED_SIGN_ITEM =
            ITEMS.register("speed_sign", () ->
                    new BlockItem(SPEED_SIGN.get(), new Item.Properties().stacksTo(64)));

    private static DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock> railSign(String name) {
        return BLOCKS.register(name, () ->
                new com.lycoris.loconautics.content.railsign.RailSignBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.METAL)
                                .strength(2.0f)
                                .sound(SoundType.NETHERITE_BLOCK)
                                .noOcclusion()
                                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                                .requiresCorrectToolForDrops()
                ));
    }

    private static DeferredHolder<Item, BlockItem> railSignItem(
            String name, DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().stacksTo(64)));
    }

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock>
            CLEARANCE_SIGN = railSign("clearance_sign");
    public static final DeferredHolder<Item, BlockItem> CLEARANCE_SIGN_ITEM = railSignItem("clearance_sign", CLEARANCE_SIGN);

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock>
            WHISTLE_SIGN = railSign("whistle_sign");
    public static final DeferredHolder<Item, BlockItem> WHISTLE_SIGN_ITEM = railSignItem("whistle_sign", WHISTLE_SIGN);

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock>
            DEAD_END_SIGN = railSign("dead_end_sign");
    public static final DeferredHolder<Item, BlockItem> DEAD_END_SIGN_ITEM = railSignItem("dead_end_sign", DEAD_END_SIGN);

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock>
            GRADIENT_SIGN = railSign("gradient_sign");
    public static final DeferredHolder<Item, BlockItem> GRADIENT_SIGN_ITEM = railSignItem("gradient_sign", GRADIENT_SIGN);

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.railsign.RailSignBlock>
            STATION_BORDER_SIGN = railSign("station_border_sign");
    public static final DeferredHolder<Item, BlockItem> STATION_BORDER_SIGN_ITEM = railSignItem("station_border_sign", STATION_BORDER_SIGN);


    public static final DeferredHolder<Item, SteelCableItem> STEEL_CABLE =
            ITEMS.register("steel_cable", () -> new SteelCableItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<Item, Item> BOILER_TUBES =
            ITEMS.register("boiler_tubes", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> INDUSTRIAL_IRON_ROD =
            ITEMS.register("industrial_iron_rod", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> VALVE_GEAR =
            ITEMS.register("valve_gear", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> TRAIN_WHEEL =
            ITEMS.register("train_wheel", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> INDUSTRIAL_IRON_SHEET =
            ITEMS.register("industrial_iron_sheet", () -> new Item(new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Item, Item> UNPROCESSED_REINFORCED_IRON_SHEET =
            ITEMS.register("unprocessed_reinforced_iron_sheet", () -> new Item(new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Item, Item> BOGEY =
            ITEMS.register("bogey", () -> new BogeyItem(new Item.Properties()));

    public static final DeferredHolder<Item, Item> TRAIN_BLUEPRINT =
            ITEMS.register("train_blueprint", () -> new com.lycoris.loconautics.content.blueprint.TrainBlueprintItem(
                    new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, Item> CREATIVE_TRAIN_RELOCATOR =
            ITEMS.register("creative_train_relocator", () -> new CreativeTrainRelocatorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.smokestack.SmokestackBlock> SMOKESTACK =
            BLOCKS.register("smokestack", () -> new com.lycoris.loconautics.content.smokestack.SmokestackBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> SMOKESTACK_ITEM =
            ITEMS.register("smokestack", () ->
                    new BlockItem(SMOKESTACK.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.smokestack.SmokestackBlockEntity>>
            SMOKESTACK_BE = BLOCK_ENTITIES.register("smokestack", () ->
            BlockEntityType.Builder
                    .of(com.lycoris.loconautics.content.smokestack.SmokestackBlockEntity::new, SMOKESTACK.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.hose.winch.HoseWinchBlock> HOSE_WINCH =
            BLOCKS.register("hose_winch", () -> new com.lycoris.loconautics.content.hose.winch.HoseWinchBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> HOSE_WINCH_ITEM =
            ITEMS.register("hose_winch", () ->
                    new BlockItem(HOSE_WINCH.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.hose.winch.HoseWinchBlockEntity>>
            HOSE_WINCH_BE = BLOCK_ENTITIES.register("hose_winch", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createHoseWinchBE, HOSE_WINCH.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlock> HOSE_NOZZLE =
            BLOCKS.register("hose_nozzle", () -> new com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> HOSE_NOZZLE_ITEM =
            ITEMS.register("hose_nozzle", () ->
                    new BlockItem(HOSE_NOZZLE.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlockEntity>>
            HOSE_NOZZLE_BE = BLOCK_ENTITIES.register("hose_nozzle", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createHoseNozzleBE, HOSE_NOZZLE.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.ball.BallBlock> BALL =
            BLOCKS.register("ball", () -> new com.lycoris.loconautics.content.ball.BallBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_RED)
                            .strength(0.5f)
                            .sound(SoundType.WOOL)
            ));

    public static final DeferredHolder<Item, BlockItem> BALL_ITEM =
            ITEMS.register("ball", () -> new BlockItem(BALL.get(), new Item.Properties()));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.ball.BallBlockEntity>>
            BALL_BE = BLOCK_ENTITIES.register("ball", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createBallBE, BALL.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.hose.link.HoseConnectorBlock> HOSE_CONNECTOR =
            BLOCKS.register("hose_connector", () -> new com.lycoris.loconautics.content.hose.link.HoseConnectorBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
            ));

    public static final DeferredHolder<Item, BlockItem> HOSE_CONNECTOR_ITEM =
            ITEMS.register("hose_connector", () ->
                    new BlockItem(HOSE_CONNECTOR.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.hose.link.HoseConnectorBlockEntity>>
            HOSE_CONNECTOR_BE = BLOCK_ENTITIES.register("hose_connector", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createHoseConnectorBE, HOSE_CONNECTOR.get())
                    .build(null));

    public static final DeferredHolder<Block, com.lycoris.loconautics.content.hatch.FluidHatchBlock> FLUID_HATCH =
            BLOCKS.register("fluid_hatch_gray", () -> new com.lycoris.loconautics.content.hatch.FluidHatchBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(3.5f)
                            .sound(SoundType.NETHERITE_BLOCK)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    public static final DeferredHolder<Item, BlockItem> FLUID_HATCH_ITEM =
            ITEMS.register("fluid_hatch_gray", () ->
                    new BlockItem(FLUID_HATCH.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<BlockEntityType<?>,
            BlockEntityType<com.lycoris.loconautics.content.hatch.FluidHatchBlockEntity>>
            FLUID_HATCH_BE = BLOCK_ENTITIES.register("fluid_hatch", () ->
            BlockEntityType.Builder
                    .of(LoconauticsRegistries::createFluidHatchBE, FLUID_HATCH.get())
                    .build(null));

    public static final DeferredHolder<Item, com.lycoris.loconautics.content.hose.HoseItem> HOSE =
            ITEMS.register("hose", () ->
                    new com.lycoris.loconautics.content.hose.HoseItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab>
            LOCONAUTICS_TAB = CREATIVE_TABS.register("main", () ->
            net.minecraft.world.item.CreativeModeTab.builder()
                    .title(net.minecraft.network.chat.Component.translatable("itemGroup.loconautics.main"))
                    .icon(() -> new net.minecraft.world.item.ItemStack(
                            com.lycoris.loconautics.content.analogcontroller.AnalogControllerBlocks
                                    .CONTROLLER_ITEMS.get(com.lycoris.loconautics.content.analogcontroller
                                            .AnalogControllerBlocks.TAB_COLOR).get()))
                    .displayItems((params, rawOutput) -> {
                        net.minecraft.world.item.CreativeModeTab.Output output = (stack, visibility) -> {
                            if (!com.lycoris.loconautics.common.experimental.ExperimentalFeature.disabled(stack.getItem())) {
                                rawOutput.accept(stack, visibility);
                            }
                        };
                        com.lycoris.loconautics.content.analogcontroller.AnalogControllerBlocks.CONTROLLER_ITEMS
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.analogcontroller
                                                .AnalogControllerBlocks.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));

                        output.accept(BEARING_AXLE_ITEM.get());
                        output.accept(TRANSMISSION_ITEM.get());
                        output.accept(BRAKE_CONTROLLER_ITEM.get());
                        output.accept(SPEEDOMETER_ITEM.get());
                        output.accept(SAFETY_ITEM.get());
                        output.accept(TYPHON_ITEM.get());
                        output.accept(SPEED_SIGN_ITEM.get());
                        output.accept(CLEARANCE_SIGN_ITEM.get());
                        output.accept(WHISTLE_SIGN_ITEM.get());
                        output.accept(DEAD_END_SIGN_ITEM.get());
                        output.accept(GRADIENT_SIGN_ITEM.get());
                        output.accept(STATION_BORDER_SIGN_ITEM.get());

                        com.lycoris.loconautics.content.dashboard.DashboardBlocks.DASHBOARD_ITEMS
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.dashboard.DashboardBlocks.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));

                        output.accept(com.lycoris.loconautics.content.trainlighting.TrainLightingBlocks.HEADLIGHT_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.trainlighting.TrainLightingBlocks.MARKER_LIGHT_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.trainlighting.TrainLightingBlocks.MOUNT_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.camera.CameraBlocks.CAMERA_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.camera.CameraBlocks.CAMERA_MONITOR_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.LOCOMOTIVE_GAUGE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.SIGNAL_LAMP_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.CAB_SIGNAL_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.SIGNAL_DISTANCE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.LOCOMOTIVE_STATUS_DISPLAY_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.VALVE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.GAUGE_BUTTON_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.GAUGE_LEVER_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.GAUGE_SWITCH_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.GAUGE_REVERSER_ITEM.get());

                        output.accept(com.simibubi.create.AllBlocks.TRACK_STATION.asStack());
                        output.accept(com.simibubi.create.AllBlocks.TRACK_SIGNAL.asStack());
                        output.accept(RAIL_SIGNAL_ITEM.get());
                        output.accept(TALL_RAIL_SIGNAL_ITEM.get());
                        output.accept(DWARF_SIGNAL_ITEM.get());
                        output.accept(SHUNTING_SIGNAL_ITEM.get());
                        output.accept(ROUTE_INDICATOR_ITEM.get());
                        output.accept(SIGNAL_REPEATER_ITEM.get());
                        output.accept(DISPATCHER_ITEM.get());
                        output.accept(DISPATCHER_SIGNAL_BOX_ITEM.get());
                        output.accept(TRACK_CIRCUIT_DETECTOR_ITEM.get());
                        output.accept(com.simibubi.create.AllBlocks.TRACK_OBSERVER.asStack());
                        output.accept(com.simibubi.create.AllBlocks.PACKAGE_POSTBOXES
                                .get(net.minecraft.world.item.DyeColor.RED).asStack());
                        output.accept(com.simibubi.create.AllBlocks.TRACK.asStack());
                        output.accept(RETARDER_TRACK_ITEM.get());
                        output.accept(com.simibubi.create.AllBlocks.RAILWAY_CASING.asStack());
                        output.accept(com.simibubi.create.AllItems.SCHEDULE.asStack());

                        output.accept(HANDBRAKE_ITEM.get());
                        output.accept(TRACK_SWITCH_ITEM.get());
                        output.accept(TURNTABLE_BEARING_ITEM.get());

                        output.accept(dev.simulated_team.simulated.index.SimBlocks.ROPE_CONNECTOR);
                        output.accept(STEEL_CABLE.get());
                        output.accept(COPYCAT_HEADSTOCK_ITEM.get());
                        output.accept(KNUCKLE_ITEM.get());
                        com.lycoris.loconautics.content.buffer.BufferBlocks.BUFFER_ITEMS
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.buffer.BufferBlocks.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));
                        output.accept(SCREW_LINK_ITEM.get());

                        output.accept(HOSE_WINCH_ITEM.get());
                        output.accept(HOSE.get());
                        output.accept(HOSE_NOZZLE_ITEM.get());
                        output.accept(HOSE_CONNECTOR_ITEM.get());
                        output.accept(FLUID_HATCH_ITEM.get());

                        com.lycoris.loconautics.content.conductorshat.ConductorsHats.HATS
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.conductorshat.ConductorsHats.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));

                        com.lycoris.loconautics.content.conductorshat.ConductorsGoggles.GOGGLES
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.conductorshat.ConductorsHats.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));

                        output.accept(INDUSTRIAL_IRON_SHEET.get());
                        output.accept(INDUSTRIAL_IRON_ROD.get());
                        output.accept(com.lycoris.loconautics.content.industrial.IndustrialBlocks.PIPE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.industrial.IndustrialBlocks.SMART_PIPE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.industrial.IndustrialBlocks.PUMP_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.industrial.IndustrialBlocks.VALVE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.industrial.IndustrialBlocks.TANK_ITEM.get());

                        output.accept(CREATIVE_TRAIN_RELOCATOR.get());
                        for (String bp : com.lycoris.loconautics.content.blueprint.TrainBlueprintItem.TAB_IDS) {
                            output.accept(com.lycoris.loconautics.content.blueprint.TrainBlueprintItem.stackOf(bp));
                        }

                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.FIREBOX_ITEM.get());
                        com.lycoris.loconautics.content.boiler.BoilerBlocks.forEachBodyItem((item, inTab) ->
                                output.accept(new net.minecraft.world.item.ItemStack(item),
                                        inTab
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));
                        output.accept(SMOKESTACK_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.STEAM_TAKEOFF_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.SMART_SAFETY_VALVE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.FIREBOX_STOCKER_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.boiler.BoilerBlocks.BOILER_BOGEY_ITEM.get());
                        output.accept(BOILER_TUBES.get());
                        output.accept(VALVE_GEAR.get());
                        output.accept(TRAIN_WHEEL.get());
                        com.lycoris.loconautics.content.combustion.SmallEngineBlocks.ENGINE_ITEMS
                                .forEach((color, item) -> output.accept(new net.minecraft.world.item.ItemStack(item.get()),
                                        color == com.lycoris.loconautics.content.combustion.SmallEngineBlocks.TAB_COLOR
                                                ? net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS
                                                : net.minecraft.world.item.CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));

                        output.accept(com.lycoris.loconautics.content.cerisene.CeriseneBlocks.RAW_CERISENE.get());
                        output.accept(com.lycoris.loconautics.content.cerisene.CeriseneBlocks.CERISENE_BLOCK_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.cerisene.CeriseneBlocks.CERISENE_BUCKET.get());

                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.AIR_COMPRESSOR_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.AIR_RESERVOIR_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.sand.SandStorageBlocks.SAND_STORAGE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.DRIVER_BRAKE_VALVE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.TRIPLE_VALVE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.BRAKE_PAD_REPAIR_KIT.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.BRAKE_HOSE_CONNECTOR_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.BRAKE_HOSE.get());
                        output.accept(com.lycoris.loconautics.content.airbrake.AirBrakeBlocks.EMERGENCY_BRAKE_ITEM.get());

                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.POLE_SHORT.get());
                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.POLE_STANDARD.get());
                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.POLE_TALL.get());
                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.WIRE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.PANTOGRAPH_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.overhead.OverheadBlocks.ELECTRIC_MOTOR_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.power.PowerBlocks.SUBSTATION_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.power.PowerBlocks.SECTION_INSULATOR_ITEM.get());

                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.PLATFORM_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.PLATFORM_SLAB_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.PLATFORM_STAIRS_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.PLATFORM_EDGE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.BALLAST_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.SLEEPER_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.TUNNEL_LINING_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.STATION_BENCH_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.STATION_CLOCK_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.PLATFORM_RAILING_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.RETAINING_WALL_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.WATER_CRANE_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.LEVEL_CROSSING_ITEM.get());
                        output.accept(com.lycoris.loconautics.content.railway.RailwayBlocks.CROSSING_BARRIER_ITEM.get());
                    })
                    .build());

    static AnalogControllerMenu createAnalogControllerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new AnalogControllerMenu(ANALOG_CONTROLLER_MENU.get(), id, inv, buf);
    }

    static BearingAxleBlockEntity createBearingAxleBE(BlockPos pos, BlockState state) {
        return new BearingAxleBlockEntity(BEARING_AXLE_BE.get(), pos, state);
    }

    static BearingAxleMenu createBearingAxleMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new BearingAxleMenu(BEARING_AXLE_MENU.get(), id, inv, buf);
    }

    static PanelFrequencyMenu createPanelFrequencyMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new PanelFrequencyMenu(PANEL_FREQUENCY_MENU.get(), id, inv, buf);
    }

    static TurntableBearingBlockEntity createTurntableBearingBE(BlockPos pos, BlockState state) {
        return new TurntableBearingBlockEntity(TURNTABLE_BEARING_BE.get(), pos, state);
    }

    static TurntablePlateBlockEntity createTurntablePlateBE(BlockPos pos, BlockState state) {
        return new TurntablePlateBlockEntity(TURNTABLE_PLATE_BE.get(), pos, state);
    }

    static ScrewLinkBlockEntity createScrewLinkBE(BlockPos pos, BlockState state) {
        return new ScrewLinkBlockEntity(SCREW_LINK_BE.get(), pos, state);
    }

    static KnuckleBlockEntity createKnuckleBE(BlockPos pos, BlockState state) {
        return new KnuckleBlockEntity(KNUCKLE_BE.get(), pos, state);
    }

    private static CopycatHeadstockBlockEntity createCopycatHeadstockBE(BlockPos pos, BlockState state) {
        return new CopycatHeadstockBlockEntity(COPYCAT_HEADSTOCK_BE.get(), pos, state);
    }

    static TransmissionBlockEntity createTransmissionBE(BlockPos pos, BlockState state) {
        return new TransmissionBlockEntity(TRANSMISSION_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.brakes.BrakeControllerBlockEntity createBrakeControllerBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.brakes.BrakeControllerBlockEntity(
                BRAKE_CONTROLLER_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.brakes.BrakeControllerMenu createBrakeControllerMenu(
            int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new com.lycoris.loconautics.content.brakes.BrakeControllerMenu(
                BRAKE_CONTROLLER_MENU.get(), id, inv, buf);
    }

    static com.lycoris.loconautics.content.railsignal.RailwaySignalBlockEntity createRailSignalBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.railsignal.RailwaySignalBlockEntity(
                RAIL_SIGNAL_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.railsignal.SignalRepeaterBlockEntity createSignalRepeaterBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.railsignal.SignalRepeaterBlockEntity(
                SIGNAL_REPEATER_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.speedometer.SpeedometerBlockEntity createSpeedometerBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.speedometer.SpeedometerBlockEntity(
                SPEEDOMETER_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.safety.SafetyBlockEntity createSafetyBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.safety.SafetyBlockEntity(SAFETY_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.typhon.TyphonBlockEntity createTyphonBE(
            BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.typhon.TyphonBlockEntity(TYPHON_BE.get(), pos, state);
    }

    static TransmissionMenu createTransmissionMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        return new TransmissionMenu(TRANSMISSION_MENU.get(), id, inv, buf);
    }

    static com.lycoris.loconautics.content.hose.winch.HoseWinchBlockEntity createHoseWinchBE(BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.hose.winch.HoseWinchBlockEntity(HOSE_WINCH_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.hose.link.HoseConnectorBlockEntity createHoseConnectorBE(BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.hose.link.HoseConnectorBlockEntity(HOSE_CONNECTOR_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.ball.BallBlockEntity createBallBE(BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.ball.BallBlockEntity(BALL_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlockEntity createHoseNozzleBE(BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlockEntity(HOSE_NOZZLE_BE.get(), pos, state);
    }

    static com.lycoris.loconautics.content.hatch.FluidHatchBlockEntity createFluidHatchBE(BlockPos pos, BlockState state) {
        return new com.lycoris.loconautics.content.hatch.FluidHatchBlockEntity(FLUID_HATCH_BE.get(), pos, state);
    }

    private LoconauticsRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
    }
}