package com.lycoris.loconautics.client.ponder;

import com.lycoris.loconautics.client.ponder.PartGui.Region;
import com.lycoris.loconautics.content.boiler.BoilerBlocks;
import com.lycoris.loconautics.content.controls.panel.PanelBlockEntity;
import com.lycoris.loconautics.content.controls.panel.PanelPart;
import com.lycoris.loconautics.content.controls.panel.PanelSlot;
import com.lycoris.loconautics.content.controls.panel.style.PanelStyles;
import com.lycoris.loconautics.content.controls.panelbutton.ButtonPart;
import com.lycoris.loconautics.content.controls.panellever.LeverPart;
import com.lycoris.loconautics.content.controls.panelswitch.SwitchPart;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.chassis.StickerBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public class PanelScenes {

    private static final BlockPos CASING_LOW = new BlockPos(2, 1, 3);
    private static final BlockPos CASING_HIGH = new BlockPos(2, 2, 3);
    private static final BlockPos PANEL = new BlockPos(2, 2, 2);

    private static final BlockPos LEFT_LAMP = new BlockPos(0, 1, 2);
    private static final BlockPos LEFT_LINK = new BlockPos(0, 2, 2);
    private static final BlockPos RIGHT_LAMP = new BlockPos(4, 1, 2);
    private static final BlockPos RIGHT_LINK = new BlockPos(4, 2, 2);

    private static final BlockPos TARGET = new BlockPos(2, 1, 1);
    private static final BlockState LAMP_OFF = Blocks.REDSTONE_LAMP.defaultBlockState();
    private static final BlockState LAMP_ON = LAMP_OFF.setValue(BlockStateProperties.LIT, true);
    private static final BlockState TRAPDOOR_SHUT = Blocks.IRON_TRAPDOOR.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
    private static final BlockState TRAPDOOR_OPEN = TRAPDOOR_SHUT.setValue(BlockStateProperties.OPEN, true);
    private static final BlockState RAIL_OFF = Blocks.POWERED_RAIL.defaultBlockState();
    private static final BlockState RAIL_ON = RAIL_OFF.setValue(BlockStateProperties.POWERED, true);
    private static final BlockState STICKER_OFF = AllBlocks.STICKER.getDefaultState()
            .setValue(BlockStateProperties.FACING, Direction.UP);
    private static final BlockState STICKER_ON = STICKER_OFF.setValue(StickerBlock.EXTENDED, true)
            .setValue(BlockStateProperties.POWERED, true);

    private static final int CLICK_TICKS = 20;
    private static final int CLICK_LANDS = 8;

    public static void parts(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_parts", PonderText.get("loconautics.ponder.panel_parts.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);

        scene.world().showSection(util.select().fromTo(CASING_LOW, CASING_HIGH), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(PANEL), Direction.SOUTH);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.panel_parts.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(91);

        click(scene, face, new ItemStack(BoilerBlocks.GAUGE_LEVER_ITEM.get()), false,
                () -> putCentered(scene, PanelSlot.BOTTOM_LEFT, new LeverPart(0, LEFT_LINK, LeverPart.DEFAULT_BODY,
                        LeverPart.DEFAULT_KNOB_COLOR, LeverPart.DEFAULT_STYLE, LeverPart.DEFAULT_OPTIONS)));
        scene.overlay().showText(110)
                .text(PonderText.get("loconautics.ponder.panel_parts.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(116);

        click(scene, face, new ItemStack(BoilerBlocks.GAUGE_BUTTON_ITEM.get()), false,
                () -> addButton(scene, PanelSlot.TOP_LEFT, LEFT_LINK));
        click(scene, face, new ItemStack(BoilerBlocks.GAUGE_SWITCH_ITEM.get()), false,
                () -> addSwitch(scene, PanelSlot.TOP_RIGHT, RIGHT_LINK, false));
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.panel_parts.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(96);

        click(scene, face, AllItems.WRENCH.asStack(), true,
                () -> scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class,
                        be -> be.removePart(PanelSlot.BOTTOM_LEFT)));
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.panel_parts.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);

        scene.overlay().showControls(face, Pointing.RIGHT, 50).leftClick();
        scene.idle(15);
        scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class, be -> be.removePart(PanelSlot.TOP_LEFT));
        scene.idle(15);
        scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class, be -> be.removePart(PanelSlot.TOP_RIGHT));
        scene.idle(25);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_parts.text_5"))
                .placeNearTarget()
                .pointAt(face);
        scene.idle(86);
    }

    public static void controls(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_controls", PonderText.get("loconautics.ponder.panel_controls.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);
        Vec3 leftLinkTop = util.vector().blockSurface(LEFT_LINK, Direction.UP);

        scene.world().showSection(util.select().fromTo(CASING_LOW, CASING_HIGH), Direction.DOWN);
        scene.world().showSection(util.select().position(PANEL), Direction.SOUTH);
        scene.world().showSection(util.select().fromTo(LEFT_LAMP, LEFT_LINK), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(RIGHT_LAMP, RIGHT_LINK), Direction.DOWN);
        scene.idle(15);

        click(scene, leftLinkTop, new ItemStack(BoilerBlocks.GAUGE_BUTTON_ITEM.get()), false,
                () -> addButton(scene, PanelSlot.TOP_LEFT, LEFT_LINK));
        scene.overlay().showText(105)
                .text(PonderText.get("loconautics.ponder.panel_controls.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(leftLinkTop);
        scene.idle(70);

        click(scene, face, ItemStack.EMPTY, false, () -> press(scene, util, LEFT_LAMP, true));
        scene.idle(41);
        press(scene, util, LEFT_LAMP, false);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_controls.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(86);

        click(scene, face, new ItemStack(BoilerBlocks.GAUGE_SWITCH_ITEM.get()), false,
                () -> addSwitch(scene, PanelSlot.TOP_RIGHT, RIGHT_LINK, false));
        click(scene, face, ItemStack.EMPTY, false, () -> {
            addSwitch(scene, PanelSlot.TOP_RIGHT, RIGHT_LINK, true);
            press(scene, util, RIGHT_LAMP, true);
        });
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_controls.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);

        click(scene, face, new ItemStack(BoilerBlocks.GAUGE_LEVER_ITEM.get()), false,
                () -> addLever(scene, PanelSlot.BOTTOM_LEFT, LEFT_LINK, 0));
        scene.overlay().showControls(face, Pointing.RIGHT, 50).rightClick();
        for (int power = 3; power <= 15; power += 4) {
            addLever(scene, PanelSlot.BOTTOM_LEFT, LEFT_LINK, power);
            if (power == 3) press(scene, util, LEFT_LAMP, true);
            scene.idle(12);
        }
        scene.idle(16);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.panel_controls.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(91);

        click(scene, face, ItemStack.EMPTY, false, () -> scene.effects().indicateRedstone(LEFT_LINK));
        scene.overlay().showText(100)
                .text(PonderText.get("loconautics.ponder.panel_controls.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(106);
    }

    public static void gui(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_gui", PonderText.get("loconautics.ponder.panel_gui.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);
        PartGui gui = PartGui.open();

        showPlain(scene, util);
        click(scene, face, AllItems.WRENCH.asStack(), false, () -> {
        });
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.panel_gui.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(55);

        gui.show(scene);
        scene.idle(36);
        gui.mark(scene, Region.LABEL);
        gui.label(scene, PonderText.get("loconautics.ponder.panel_gui.sample_label"));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_gui.text_2"))
                .attachKeyFrame();
        scene.idle(86);

        gui.mark(scene, Region.SIGNAL);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_gui.text_3"))
                .attachKeyFrame();
        gui.frequency(scene, 0, new ItemStack(Items.GOLD_INGOT));
        scene.idle(30);
        gui.frequency(scene, 1, new ItemStack(Items.REDSTONE));
        scene.idle(60);

        gui.mark(scene, Region.VIEW);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_gui.text_4"))
                .attachKeyFrame();
        scene.idle(86);

        gui.mark(scene, Region.STYLE);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_gui.text_5"))
                .attachKeyFrame();
        scene.idle(20);
        gui.style(scene, 1);
        scene.idle(30);
        gui.style(scene, 0);
        scene.idle(40);

        gui.mark(scene);
        gui.hide(scene);
        scene.idle(15);
    }

    public static void look(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_look", PonderText.get("loconautics.ponder.panel_look.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);
        PartGui gui = PartGui.open();
        int look = ButtonPart.DEFAULT_OPTIONS ^ (1 << PanelStyles.BUTTON_LIGHT) ^ (1 << PanelStyles.BUTTON_GLASS);

        showPlain(scene, util);
        click(scene, face, AllItems.WRENCH.asStack(), false, () -> {
        });
        gui.show(scene);
        scene.idle(20);

        gui.mark(scene, Region.BODY);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_look.text_1"))
                .attachKeyFrame();
        scene.idle(20);
        gui.body(scene, 1);
        scene.idle(66);

        gui.mark(scene, Region.COLOR);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_look.text_2"))
                .attachKeyFrame();
        scene.idle(20);
        gui.color(scene, 14);
        scene.idle(66);

        gui.mark(scene, Region.OPTIONS);
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.panel_look.text_3"))
                .attachKeyFrame();
        scene.idle(20);
        gui.toggleOption(scene, PanelStyles.BUTTON_LIGHT);
        scene.idle(20);
        gui.toggleOption(scene, PanelStyles.BUTTON_GLASS);
        scene.idle(56);

        gui.mark(scene, Region.INVERT);
        scene.overlay().showText(130)
                .text(PonderText.get("loconautics.ponder.panel_look.text_4"))
                .attachKeyFrame();
        scene.idle(20);
        gui.inverted(scene, true);
        scene.idle(116);

        gui.mark(scene, Region.CONFIRM);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_look.text_5"))
                .attachKeyFrame();
        scene.idle(70);

        gui.mark(scene);
        gui.hide(scene);
        scene.idle(15);
        scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class,
                be -> be.replacePart(PanelSlot.TOP_LEFT, new ButtonPart(0L, LEFT_LINK, 1, 14,
                        ButtonPart.DEFAULT_STYLE, look)));
        scene.idle(30);
    }

    public static void glass(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_glass", PonderText.get("loconautics.ponder.panel_glass.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);
        int cased = ButtonPart.DEFAULT_OPTIONS | (1 << PanelStyles.BUTTON_GLASS);

        scene.world().showSection(util.select().fromTo(CASING_LOW, CASING_HIGH), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(PANEL), Direction.SOUTH);
        scene.world().showSection(util.select().fromTo(LEFT_LAMP, LEFT_LINK), Direction.DOWN);
        putCentered(scene, PanelSlot.TOP_LEFT, new ButtonPart(0L, LEFT_LINK, ButtonPart.DEFAULT_BODY,
                ButtonPart.DEFAULT_CAP_COLOR, ButtonPart.DEFAULT_STYLE, cased));
        scene.idle(20);

        click(scene, face, ItemStack.EMPTY, false, () -> {
        });
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_glass.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);

        click(scene, face, ItemStack.EMPTY, true,
                () -> scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class,
                        be -> be.setGlassOpen(PanelSlot.TOP_LEFT, true)));
        scene.idle(16);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_glass.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);

        click(scene, face, ItemStack.EMPTY, false, () -> press(scene, util, LEFT_LAMP, true));
        scene.idle(20);
        press(scene, util, LEFT_LAMP, false);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_glass.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);

        click(scene, face, ItemStack.EMPTY, true,
                () -> scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class,
                        be -> be.setGlassOpen(PanelSlot.TOP_LEFT, false)));
        scene.idle(16);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_glass.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(86);
    }

    public static void targets(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "panel_targets", PonderText.get("loconautics.ponder.panel_targets.header"));
        Vec3 face = util.vector().blockSurface(PANEL, Direction.NORTH);
        Vec3 targetTop = util.vector().blockSurface(TARGET, Direction.NORTH);
        ItemStack button = new ItemStack(BoilerBlocks.GAUGE_BUTTON_ITEM.get());

        scene.world().showSection(util.select().fromTo(CASING_LOW, CASING_HIGH), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(PANEL), Direction.SOUTH);
        scene.world().showSection(util.select().position(TARGET), Direction.DOWN);
        scene.idle(15);

        click(scene, targetTop, button, true, () -> {
        });
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.panel_targets.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(targetTop);
        scene.idle(96);

        click(scene, face, button, false, () -> addButton(scene, PanelSlot.TOP_LEFT, TARGET));
        click(scene, face, ItemStack.EMPTY, false, () -> setTarget(scene, LAMP_ON, true));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_targets.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(face);
        scene.idle(70);
        setTarget(scene, LAMP_OFF, false);
        scene.idle(10);

        setTarget(scene, TRAPDOOR_SHUT, true);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_targets.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(targetTop);
        scene.idle(30);
        click(scene, face, ItemStack.EMPTY, false, () -> setTarget(scene, TRAPDOOR_OPEN, false));
        scene.idle(50);
        setTarget(scene, TRAPDOOR_SHUT, false);
        scene.idle(10);

        setTarget(scene, RAIL_OFF, true);
        scene.idle(15);
        click(scene, face, ItemStack.EMPTY, false, () -> setTarget(scene, RAIL_ON, false));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.panel_targets.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(targetTop);
        scene.idle(30);
        setTarget(scene, RAIL_OFF, false);
        scene.idle(10);

        setTarget(scene, STICKER_OFF, true);
        scene.idle(15);
        click(scene, face, ItemStack.EMPTY, false, () -> setTarget(scene, STICKER_ON, false));
        scene.idle(50);
    }

    private static void setTarget(CreateSceneBuilder scene, BlockState state, boolean particles) {
        scene.world().setBlock(TARGET, state, particles);
        if (state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED)
                || state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) {
            scene.effects().indicateRedstone(TARGET);
        }
    }

    private static void showPlain(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.world().showSection(util.select().fromTo(CASING_LOW, CASING_HIGH), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(PANEL), Direction.SOUTH);
        putCentered(scene, PanelSlot.TOP_LEFT, new ButtonPart(0L, LEFT_LINK, ButtonPart.DEFAULT_BODY,
                ButtonPart.DEFAULT_CAP_COLOR, ButtonPart.DEFAULT_STYLE, ButtonPart.DEFAULT_OPTIONS));
        scene.idle(20);
    }

    private static void click(CreateSceneBuilder scene, Vec3 at, ItemStack item, boolean sneaking, Runnable change) {
        var hand = scene.overlay().showControls(at, Pointing.RIGHT, CLICK_TICKS).rightClick();
        if (sneaking) hand = hand.whileSneaking();
        if (!item.isEmpty()) hand = hand.withItem(item);
        scene.idle(CLICK_LANDS);
        change.run();
        scene.idle(CLICK_TICKS - CLICK_LANDS + 2);
    }

    private static void addButton(CreateSceneBuilder scene, PanelSlot slot, BlockPos link) {
        put(scene, slot, new ButtonPart(0L, link, ButtonPart.DEFAULT_BODY, ButtonPart.DEFAULT_CAP_COLOR,
                ButtonPart.DEFAULT_STYLE, ButtonPart.DEFAULT_OPTIONS));
    }

    private static void addSwitch(CreateSceneBuilder scene, PanelSlot slot, BlockPos link, boolean on) {
        put(scene, slot, new SwitchPart(on ? SwitchPart.MAX_POWER : 0, link,
                SwitchPart.DEFAULT_BODY, SwitchPart.DEFAULT_KNOB_COLOR, SwitchPart.DEFAULT_STYLE, SwitchPart.DEFAULT_OPTIONS));
    }

    private static void addLever(CreateSceneBuilder scene, PanelSlot slot, BlockPos link, int power) {
        put(scene, slot, new LeverPart(power, link, LeverPart.DEFAULT_BODY, LeverPart.DEFAULT_KNOB_COLOR,
                LeverPart.DEFAULT_STYLE, LeverPart.DEFAULT_OPTIONS));
    }

    private static void putCentered(CreateSceneBuilder scene, PanelSlot slot, PanelPart part) {
        scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class, be -> be.putPart(slot, part, true));
    }

    private static void put(CreateSceneBuilder scene, PanelSlot slot, PanelPart part) {
        scene.world().modifyBlockEntity(PANEL, PanelBlockEntity.class, be -> {
            if (be.hasPart(slot)) {
                be.replacePart(slot, part);
            } else {
                be.putPart(slot, part);
            }
        });
    }

    private static void press(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos lamp, boolean lit) {
        scene.world().modifyBlocks(util.select().position(lamp),
                state -> state.setValue(BlockStateProperties.LIT, lit), false);
        if (lit) scene.effects().indicateRedstone(lamp.above());
    }

    private static CreateSceneBuilder open(SceneBuilder builder, String id, String title) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        return scene;
    }
}
