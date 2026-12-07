package com.lycoris.loconautics.client.ponder;

import com.lycoris.loconautics.content.hose.winch.HoseWinchBlock;
import com.lycoris.loconautics.content.hose.winch.HoseWinchBlockEntity;
import com.lycoris.loconautics.registry.LoconauticsRegistries;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public class HoseScenes {

    private static final BlockPos STAND_MOUNT = new BlockPos(2, 1, 2);
    private static final BlockPos STAND = new BlockPos(2, 2, 2);
    private static final BlockPos STAND_REEL_NEAR = new BlockPos(3, 2, 2);
    private static final BlockPos STAND_COG_MID = new BlockPos(3, 1, 2);
    private static final BlockPos STAND_COG_LOW = new BlockPos(3, 0, 2);
    private static final BlockPos STAND_NOZZLE = new BlockPos(2, 1, 0);
    private static final BlockPos STAND_LEVER_MOUNT = new BlockPos(1, 1, 2);
    private static final BlockPos STAND_LEVER = new BlockPos(1, 2, 2);
    private static final Vec3 END_STAND_NEAR = new Vec3(2.5, 1.5, 1.5);
    private static final Vec3 END_STAND_HALF = new Vec3(2.5, 1.5, 1.0);
    private static final Vec3 END_STAND_OUT = new Vec3(2.5, 1.5, 0.5);

    private static final BlockPos F_LOOSE = new BlockPos(4, 1, 1);
    private static final Vec3 END_F_LOOSE = new Vec3(4.5, 1.5, 1.5);
    private static final Vec3 PULL_OUT_F = new Vec3(2.0, -1.1875, 0.0);

    private static final BlockPos WINCH_MOUNT = new BlockPos(2, 1, 4);
    private static final BlockPos WINCH = new BlockPos(2, 2, 4);

    private static final BlockPos PUMP = new BlockPos(2, 3, 4);
    private static final BlockPos SOURCE = new BlockPos(2, 4, 4);
    private static final BlockPos PUMP_COG = new BlockPos(3, 3, 4);
    private static final BlockPos PUMP_SHAFT_NEAR = new BlockPos(3, 2, 4);
    private static final BlockPos PUMP_SHAFT_FAR = new BlockPos(3, 1, 4);
    private static final BlockPos PUMP_SHAFT_BASE = new BlockPos(3, 0, 4);

    private static final BlockPos TOWER_TANK = new BlockPos(2, 1, 1);
    private static final BlockPos SOCKET = new BlockPos(2, 2, 1);
    private static final BlockPos DOCKED = new BlockPos(2, 3, 1);
    private static final BlockPos CONNECTOR = new BlockPos(2, 2, 1);
    private static final BlockPos RELAY_MOUNT = new BlockPos(2, 1, 2);
    private static final BlockPos RELAY = new BlockPos(2, 2, 2);
    private static final BlockPos RELAY_TANK = new BlockPos(2, 1, 0);
    private static final BlockPos RELAY_CONNECTOR = new BlockPos(2, 2, 0);

    private static final BlockPos SOCKET_MOUNT = new BlockPos(2, 1, 2);
    private static final BlockPos SOCKET_ALONE = new BlockPos(2, 2, 2);
    private static final BlockPos NOZZLE_ALONE = new BlockPos(2, 3, 2);
    private static final BlockPos SCAFFOLD = new BlockPos(1, 1, 2);
    private static final BlockPos LEVER = new BlockPos(1, 2, 2);

    private static final BlockPos LEGS_FROM = new BlockPos(1, 1, 2);
    private static final BlockPos LEGS_TO = new BlockPos(3, 1, 2);
    private static final BlockPos FIREBOX = new BlockPos(1, 2, 2);
    private static final BlockPos BODY_FIRST = new BlockPos(2, 2, 2);
    private static final BlockPos BODY_LAST = new BlockPos(3, 2, 2);
    private static final BlockPos BOILER_SOCKET = new BlockPos(2, 3, 2);
    private static final BlockPos BOILER_NOZZLE = new BlockPos(2, 4, 2);

    private static final Vec3 END_LOOSE_SIDE = new Vec3(3.5, 1.5, 0.5);
    private static final Vec3 END_DOCKED = new Vec3(2.5, 2.6875, 1.5);

    private static final BlockPos LINK_TANK = new BlockPos(2, 1, 4);
    private static final BlockPos LINK_PUMP = new BlockPos(2, 2, 4);
    private static final BlockPos LINK_A = new BlockPos(2, 3, 4);
    private static final BlockPos LINK_COG = new BlockPos(3, 2, 4);
    private static final BlockPos LINK_SHAFT = new BlockPos(3, 1, 4);
    private static final BlockPos LINK_B_TANK = new BlockPos(2, 1, 0);
    private static final BlockPos LINK_B = new BlockPos(2, 2, 0);
    private static final Vec3 END_LINK_A = new Vec3(2.5, 3.6875, 4.5);
    private static final Vec3 END_LINK_B = new Vec3(2.5, 2.6875, 0.5);

    private static final int RUN_WINCH_X = 8;
    private static final int RUN_STEP = 3;
    private static final int RUN_RELAYS = 9;
    private static final int RUN_END_X = RUN_WINCH_X + RUN_STEP * (RUN_RELAYS + 1);
    private static final int RUN_SHIFT = -6;

    private static final Vec3 END_RELAY = new Vec3(2.5, 2.3125, 2.5);
    private static final Vec3 END_RELAY_FAR = new Vec3(2.5, 2.6875, 0.5);

    private static final int HOSE_LEAD_TICKS = 1;
    private static final float SLOW_RPM = 8.0f;
    private static final float FAST_RPM = 24.0f;
    private static final float FREE_RPM = 32.0f;

    private static final Vec3 DOCK_DROP = new Vec3(0.0, -0.8125, 0.0);
    private static final Vec3 PULL_OUT = new Vec3(1.0, -1.1875, -1.0);
    private static final Vec3 PUSH_IN = new Vec3(-1.0, 1.1875, 1.0);

    public static void winch(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_winch", PonderText.get("loconautics.ponder.hose_winch.header"), STAND_COG_LOW);

        scene.world().showSection(util.select().position(STAND_MOUNT), Direction.DOWN);
        scene.idle(8);
        hosed(scene, STAND);
        scene.world().showSection(util.select().position(STAND), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_winch.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(70);

        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(STAND_NOZZLE), Direction.DOWN);
        scene.idle(8);
        hose(scene, STAND, END_STAND_OUT, 0.0f);
        scene.idle(10);
        showDrive(scene, util);
        scene.idle(10);
        setSpin(scene, util, -SLOW_RPM);
        scene.effects().rotationSpeedIndicator(STAND_REEL_NEAR);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_winch.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND_REEL_NEAR));
        drag(scene, nozzle, new Vec3(0.0, 0.0, 1.0), STAND, END_STAND_OUT, END_STAND_NEAR, -SLOW_RPM, 60);
        scene.idle(86);

        setSpin(scene, util, SLOW_RPM);
        scene.effects().rotationDirectionIndicator(STAND_REEL_NEAR);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_winch.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND_REEL_NEAR));
        drag(scene, nozzle, new Vec3(0.0, 0.0, -1.0), STAND, END_STAND_NEAR, END_STAND_OUT, SLOW_RPM, 60);
        scene.idle(91);

        setSpin(scene, util, -FAST_RPM);
        scene.effects().rotationSpeedIndicator(STAND_REEL_NEAR);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_winch.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND_REEL_NEAR));
        drag(scene, nozzle, new Vec3(0.0, 0.0, 1.0), STAND, END_STAND_OUT, END_STAND_NEAR, -FAST_RPM, 20);
        scene.idle(86);

        setSpin(scene, util, 0.0f);
        scene.overlay().showOutline(PonderPalette.RED, "winch", util.select().position(STAND), 70);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_winch.text_5"))
                .attachKeyFrame()
                .colored(PonderPalette.RED)
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(86);
    }

    public static void freeSpin(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_winch_free", PonderText.get("loconautics.ponder.hose_winch_free.header"), STAND_COG_LOW);

        scene.world().showSection(util.select().position(STAND_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, STAND);
        scene.world().showSection(util.select().position(STAND), Direction.DOWN);
        scene.idle(5);
        showDrive(scene, util);
        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(STAND_NOZZLE), Direction.DOWN);
        scene.world().moveSection(nozzle, new Vec3(0.0, 0.0, 1.0), 0);
        scene.idle(8);
        hose(scene, STAND, END_STAND_NEAR, 0.0f);
        scene.idle(10);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_winch_free.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(80);

        scene.world().showSection(util.select().position(STAND_LEVER_MOUNT), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(STAND_LEVER), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(STAND_LEVER), Pointing.DOWN, 30)
                .rightClick();
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(STAND_LEVER));
        scene.world().modifyBlock(STAND, state -> state.setValue(BlockStateProperties.POWERED, true), false);
        scene.effects().indicateRedstone(STAND_LEVER);
        scene.idle(10);
        setSpin(scene, util, FREE_RPM);
        scene.effects().rotationSpeedIndicator(STAND_REEL_NEAR);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_winch_free.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        drag(scene, nozzle, new Vec3(0.0, 0.0, -0.5), STAND, END_STAND_NEAR, END_STAND_HALF, FREE_RPM, 60);
        scene.idle(101);

        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_winch_free.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND_REEL_NEAR));
        drag(scene, nozzle, new Vec3(0.0, 0.0, -0.5), STAND, END_STAND_HALF, END_STAND_OUT, FREE_RPM, 60);
        scene.idle(101);

        setSpin(scene, util, -SLOW_RPM);
        scene.effects().rotationDirectionIndicator(STAND_REEL_NEAR);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_winch_free.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        drag(scene, nozzle, new Vec3(0.0, 0.0, 1.0), STAND, END_STAND_OUT, END_STAND_NEAR, -SLOW_RPM, 60);
        setSpin(scene, util, 0.0f);
        scene.idle(86);
    }

    public static void connect(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_connect", PonderText.get("loconautics.ponder.hose_connect.header"), STAND_COG_LOW);

        scene.world().showSection(util.select().position(STAND_MOUNT), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(STAND), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(STAND_NOZZLE), Direction.DOWN);
        scene.idle(12);
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.hose_connect.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(STAND), Pointing.DOWN, 40)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(30);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connect.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(86);

        scene.overlay().showLine(PonderPalette.GREEN, util.vector().topOf(STAND), END_STAND_OUT, 70);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connect.text_3"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND_NOZZLE));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(STAND), Pointing.DOWN, 40)
                .rightClick()
                .whileSneaking()
                .withItem(hoseItem());
        scene.idle(30);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connect.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(STAND), Pointing.DOWN, 25)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(20);
        scene.overlay().showControls(util.vector().topOf(STAND_NOZZLE), Pointing.DOWN, 25)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        hosed(scene, STAND);
        hose(scene, STAND, END_STAND_OUT, 0.0f);
        scene.idle(10);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connect.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(STAND));
        scene.idle(86);
    }

    public static void nozzle(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_nozzle", PonderText.get("loconautics.ponder.hose_nozzle.header"));

        scene.world().showSection(util.select().position(WINCH_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, WINCH);
        scene.world().showSection(util.select().position(WINCH), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(TOWER_TANK, SOCKET), Direction.DOWN);
        scene.idle(10);
        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(DOCKED), Direction.DOWN);
        scene.world().moveSection(nozzle, new Vec3(1.0, -2.0, -1.0), 0);
        scene.world().modifyBlock(DOCKED, state -> state.setValue(BlockStateProperties.POWERED, false), false);
        scene.idle(10);
        hose(scene, WINCH, END_LOOSE_SIDE, 0.0f);
        scene.idle(10);

        scene.overlay().showControls(util.vector().topOf(new BlockPos(3, 1, 0)), Pointing.DOWN, 40)
                .rightClick();
        scene.idle(25);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_nozzle.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(3, 1, 0)));
        scene.idle(86);

        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.hose_nozzle.text_2"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(3, 1, 0)));
        scene.idle(96);

        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.hose_nozzle.text_3"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(3, 1, 0)));
        scene.idle(96);

        scene.world().modifyBlock(DOCKED, state -> state.setValue(BlockStateProperties.POWERED, true), false);
        scene.overlay().showOutline(PonderPalette.GREEN, "socket", util.select().position(SOCKET), 60);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_nozzle.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET));
        drag(scene, nozzle, PUSH_IN, WINCH, END_LOOSE_SIDE, END_DOCKED, 0.0f, 20);
        scene.idle(101);

        scene.world().modifyBlock(DOCKED, state -> state.setValue(BlockStateProperties.POWERED, false), false);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_nozzle.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET));
        drag(scene, nozzle, PULL_OUT, WINCH, END_DOCKED, END_LOOSE_SIDE, 0.0f, 20);
        scene.idle(86);
    }

    public static void fluid(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_fluid", PonderText.get("loconautics.ponder.hose_fluid.header"), PUMP_SHAFT_BASE);
        Selection pump = util.select().position(PUMP);
        Selection drive = driveOf(util);

        scene.world().showSection(util.select().position(WINCH_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, WINCH);
        scene.world().showSection(util.select().position(WINCH), Direction.DOWN);
        scene.idle(5);
        scene.world().modifyBlock(SOCKET, state -> state.setValue(BlockStateProperties.OPEN, true), false);
        scene.world().showSection(util.select().fromTo(TOWER_TANK, SOCKET), Direction.DOWN);
        scene.idle(8);
        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(DOCKED), Direction.DOWN);
        scene.world().moveSection(nozzle, DOCK_DROP, 0);
        scene.idle(8);
        hose(scene, WINCH, END_DOCKED, 0.0f);
        scene.world().showSection(pump, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(SOURCE), Direction.DOWN);
        scene.idle(5);
        scene.world().modifyBlockEntity(SOURCE, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 24000), FluidAction.EXECUTE));
        scene.idle(10);
        scene.overlay().showText(110)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(PUMP));
        scene.idle(70);

        scene.world().showSection(util.select().position(PUMP_COG), Direction.DOWN);
        scene.idle(5);
        scene.world().restoreBlocks(util.select().position(PUMP_SHAFT_BASE));
        scene.world().showSection(util.select().fromTo(PUMP_SHAFT_NEAR, PUMP_SHAFT_FAR), Direction.DOWN);
        scene.idle(41);
        pumpSpeed(scene, pump, drive, 64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationSpeedIndicator(PUMP_COG);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().centerOf(PUMP_COG));
        scene.idle(91);

        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_3"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(WINCH));
        scene.idle(86);

        scene.overlay().showOutline(PonderPalette.GREEN, "socket", util.select().position(SOCKET), 70);
        scene.world().modifyBlockEntity(TOWER_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(105)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET));
        scene.idle(111);

        pumpSpeed(scene, pump, drive, -64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationDirectionIndicator(PUMP_COG);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(PUMP));
        scene.idle(101);

        pumpSpeed(scene, pump, drive, 64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.world().modifyBlock(DOCKED, state -> state.setValue(BlockStateProperties.POWERED, false), false);
        drag(scene, nozzle, PULL_OUT_F, WINCH, END_DOCKED, END_F_LOOSE, 0.0f, 20);
        scene.effects().emitParticles(new Vec3(4.5, 1.2, 1.5),
                scene.effects().simpleParticleEmitter(ParticleTypes.FALLING_WATER, new Vec3(0.0, -0.15, 0.0)),
                3.0f, 40);
        scene.overlay().showText(115)
                .text(PonderText.get("loconautics.ponder.hose_fluid.text_6"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(F_LOOSE));
        scene.idle(121);
    }

    public static void connector(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_connector", PonderText.get("loconautics.ponder.hose_connector.header"));

        scene.world().showSection(util.select().position(TOWER_TANK), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(CONNECTOR), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_connector.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(70);

        scene.world().showSection(util.select().position(WINCH_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, WINCH);
        scene.world().showSection(util.select().position(WINCH), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(PUMP), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(SOURCE), Direction.DOWN);
        scene.world().modifyBlockEntity(SOURCE, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 24000), FluidAction.EXECUTE));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(WINCH), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        scene.overlay().showControls(util.vector().topOf(CONNECTOR), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        hose(scene, WINCH, END_DOCKED, 0.0f);
        HosePreviewStrands.attach(scene, CONNECTOR);
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.hose_connector.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(WINCH));
        scene.idle(70);

        scene.world().showSection(util.select().position(PUMP_COG), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(PUMP_SHAFT_NEAR, PUMP_SHAFT_FAR), Direction.DOWN);
        scene.idle(21);
        pumpSpeed(scene, pumpOf(util), driveOf(util), 64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationSpeedIndicator(PUMP_COG);
        scene.world().modifyBlockEntity(TOWER_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_connector.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(91);

        pumpSpeed(scene, pumpOf(util), driveOf(util), -64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationDirectionIndicator(PUMP_COG);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_connector.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(70);

        pumpSpeed(scene, pumpOf(util), driveOf(util), 0.0f);
        scene.overlay().showControls(util.vector().topOf(CONNECTOR), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(AllItems.WRENCH.get()));
        scene.idle(25);
        scene.overlay().showOutline(PonderPalette.RED, "connector", util.select().position(CONNECTOR), 60);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_connector.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(101);
    }

    public static void ropeConnector(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_rope_connector", PonderText.get("loconautics.ponder.hose_rope_connector.header"), PUMP_SHAFT_BASE);

        scene.world().showSection(util.select().fromTo(RELAY_MOUNT, RELAY), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(RELAY));
        scene.idle(70);

        scene.world().showSection(util.select().position(WINCH_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, WINCH);
        scene.world().showSection(util.select().position(WINCH), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(PUMP), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(SOURCE), Direction.DOWN);
        scene.world().modifyBlockEntity(SOURCE, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 24000), FluidAction.EXECUTE));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(WINCH), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        scene.overlay().showControls(util.vector().topOf(RELAY), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        hose(scene, WINCH, END_RELAY, 0.0f);
        HosePreviewStrands.attach(scene, RELAY);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(RELAY));
        scene.idle(70);

        scene.world().showSection(util.select().position(RELAY_TANK), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(RELAY_CONNECTOR), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(RELAY), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        scene.overlay().showControls(util.vector().topOf(RELAY_CONNECTOR), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        HosePreviewStrands.attach(scene, RELAY_CONNECTOR);
        HosePreviewStrands.draw(scene, RELAY_CONNECTOR, sagging(END_RELAY, END_RELAY_FAR));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_3"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(RELAY_CONNECTOR));
        scene.idle(70);

        scene.world().showSection(util.select().position(PUMP_COG), Direction.DOWN);
        scene.idle(5);
        scene.world().restoreBlocks(util.select().position(PUMP_SHAFT_BASE));
        scene.world().showSection(util.select().fromTo(PUMP_SHAFT_NEAR, PUMP_SHAFT_FAR), Direction.DOWN);
        scene.idle(15);
        pumpSpeed(scene, pumpOf(util), driveOf(util), 64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationSpeedIndicator(PUMP_COG);
        scene.world().modifyBlockEntity(RELAY_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_4"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(RELAY_CONNECTOR));
        scene.idle(101);

        scene.overlay().showText(115)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_5"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(RELAY));
        scene.idle(70);

        scene.world().hideSection(util.select().everywhere(), Direction.UP);
        scene.idle(30);
        scene.rotateCameraY(-90);
        scene.idle(30);

        BlockPos runWinch = new BlockPos(RUN_WINCH_X, 2, 2);
        Selection runPump = util.select().position(RUN_WINCH_X, 3, 2);
        Selection runDrive = util.select().position(RUN_WINCH_X, 3, 1)
                .add(util.select().fromTo(RUN_WINCH_X, 1, 1, RUN_WINCH_X, 2, 1));
        ElementLink<WorldSectionElement> strip = scene.world().showIndependentSection(
                util.select().fromTo(RUN_WINCH_X - 2, 0, 0, RUN_END_X + 2, 0, 4), Direction.DOWN);
        scene.world().moveSection(strip, new Vec3(RUN_SHIFT, 0.0, 0.0), 0);
        scene.idle(20);

        merge(scene, strip, util.select().position(RUN_WINCH_X, 1, 2));
        scene.idle(4);
        hosed(scene, runWinch);
        merge(scene, strip, util.select().position(runWinch));
        scene.idle(4);
        merge(scene, strip, runPump);
        scene.idle(4);
        merge(scene, strip, util.select().position(RUN_WINCH_X, 4, 2));
        scene.idle(4);
        merge(scene, strip, runDrive);
        scene.idle(15);

        double runStartX = RUN_WINCH_X + RUN_SHIFT + 0.5;
        scene.overlay().showLine(PonderPalette.GREEN, new Vec3(runStartX, 3.0, 2.5),
                new Vec3(runStartX + 28.0, 3.0, 2.5), 90);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_6"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(RUN_WINCH_X + RUN_SHIFT, 2, 2)));
        scene.idle(90);

        Vec3 previous = null;
        for (int k = 1; k <= RUN_RELAYS; k++) {
            int x = RUN_WINCH_X + RUN_STEP * k;
            BlockPos relay = new BlockPos(x, 2, 2);
            merge(scene, strip, util.select().position(x, 1, 2));
            scene.idle(k <= 2 ? 6 : 3);
            merge(scene, strip, util.select().position(relay));
            scene.idle(k <= 2 ? 6 : 3);
            Vec3 attach = new Vec3(x + 0.5, 2.3125, 2.5);
            HosePreviewStrands.attach(scene, relay);
            if (k == 1) {
                hose(scene, runWinch, attach, 0.0f);
            } else {
                HosePreviewStrands.draw(scene, relay, sagging(previous, attach));
            }
            previous = attach;
            scene.idle(k == 1 ? 10 : 2);
        }

        scene.idle(10);
        scene.world().moveSection(strip, new Vec3(-RUN_STEP * RUN_RELAYS, 0.0, 0.0), 110);
        scene.idle(120);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_7"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(RUN_END_X + RUN_SHIFT - RUN_STEP * RUN_RELAYS - RUN_STEP, 2, 2)));
        scene.idle(80);
        merge(scene, strip, util.select().position(RUN_END_X, 1, 2));
        scene.idle(8);
        merge(scene, strip, util.select().position(RUN_END_X, 2, 2));
        scene.idle(8);
        HosePreviewStrands.attach(scene, new BlockPos(RUN_END_X, 2, 2));
        HosePreviewStrands.draw(scene, new BlockPos(RUN_END_X, 2, 2),
                sagging(previous, new Vec3(RUN_END_X + 0.5, 2.6875, 2.5)));
        scene.idle(20);

        pumpSpeed(scene, runPump, runDrive, 64.0f);
        scene.world().propagatePipeChange(new BlockPos(RUN_WINCH_X, 3, 2));
        scene.world().modifyBlockEntity(new BlockPos(RUN_END_X, 1, 2), FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(105)
                .text(PonderText.get("loconautics.ponder.hose_rope_connector.text_8"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(RUN_END_X + RUN_SHIFT - RUN_STEP * RUN_RELAYS, 1, 2)));
        scene.idle(111);
    }

    public static void connectorSpeed(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_connector_speed", PonderText.get("loconautics.ponder.hose_connector_speed.header"));

        scene.world().showSection(util.select().position(TOWER_TANK), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(CONNECTOR), Direction.DOWN);
        scene.world().showSection(util.select().position(WINCH_MOUNT), Direction.DOWN);
        scene.idle(5);
        hosed(scene, WINCH);
        scene.world().showSection(util.select().position(WINCH), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(PUMP), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(SOURCE), Direction.DOWN);
        scene.world().modifyBlockEntity(SOURCE, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 24000), FluidAction.EXECUTE));
        scene.idle(10);
        hose(scene, WINCH, END_DOCKED, 0.0f);
        HosePreviewStrands.attach(scene, CONNECTOR);
        scene.world().showSection(util.select().position(PUMP_COG), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(PUMP_SHAFT_NEAR, PUMP_SHAFT_FAR), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(120)
                .text(PonderText.get("loconautics.ponder.hose_connector_speed.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(126);

        pumpSpeed(scene, pumpOf(util), driveOf(util), SLOW_RPM);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationSpeedIndicator(PUMP_COG);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connector_speed.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(86);

        pumpSpeed(scene, pumpOf(util), driveOf(util), 64.0f);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationSpeedIndicator(PUMP_COG);
        scene.world().modifyBlockEntity(TOWER_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connector_speed.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(86);

        pumpSpeed(scene, pumpOf(util), driveOf(util), -SLOW_RPM);
        scene.world().propagatePipeChange(PUMP);
        scene.effects().rotationDirectionIndicator(PUMP_COG);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connector_speed.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(CONNECTOR));
        scene.idle(86);
    }

    public static void connectorLink(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "hose_connector_link", PonderText.get("loconautics.ponder.hose_connector_link.header"));

        scene.world().showSection(util.select().position(LINK_TANK), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LINK_PUMP), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LINK_A), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LINK_B_TANK), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LINK_B), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_connector_link.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(LINK_A));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(LINK_A), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        scene.overlay().showControls(util.vector().topOf(LINK_B), Pointing.DOWN, 30)
                .rightClick()
                .withItem(hoseItem());
        scene.idle(25);
        HosePreviewStrands.attach(scene, LINK_A);
        HosePreviewStrands.attach(scene, LINK_B);
        HosePreviewStrands.draw(scene, LINK_B, sagging(END_LINK_A, END_LINK_B));
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.hose_connector_link.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(LINK_B));
        scene.idle(70);

        scene.world().showSection(util.select().position(LINK_COG), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LINK_SHAFT), Direction.DOWN);
        scene.idle(16);
        pumpSpeed(scene, util.select().position(LINK_PUMP),
                util.select().position(LINK_COG).add(util.select().position(LINK_SHAFT)), 64.0f);
        scene.world().propagatePipeChange(LINK_PUMP);
        scene.effects().rotationSpeedIndicator(LINK_COG);
        scene.world().modifyBlockEntity(LINK_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connector_link.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(LINK_A));
        scene.idle(86);

        scene.world().modifyBlockEntity(LINK_B_TANK, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.hose_connector_link.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(LINK_B));
        scene.idle(86);

        scene.overlay().showText(115)
                .text(PonderText.get("loconautics.ponder.hose_connector_link.text_5"))
                .colored(PonderPalette.RED)
                .placeNearTarget()
                .pointAt(util.vector().topOf(LINK_A));
        scene.idle(121);
    }

    private static void merge(CreateSceneBuilder scene, ElementLink<WorldSectionElement> strip, Selection selection) {
        scene.world().showSectionAndMerge(selection, Direction.DOWN, strip);
    }

    public static void socket(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "nozzle_socket", PonderText.get("loconautics.ponder.nozzle_socket.header"));

        scene.world().showSection(util.select().position(SOCKET_MOUNT), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(SOCKET_ALONE), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(95)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_ALONE));
        scene.idle(70);

        scene.overlay().showControls(util.vector().topOf(SOCKET_ALONE), Pointing.DOWN, 30)
                .rightClick();
        scene.idle(31);
        scene.world().modifyBlock(SOCKET_ALONE, state -> state.setValue(BlockStateProperties.OPEN, true), false);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_ALONE));
        scene.idle(55);

        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(NOZZLE_ALONE), Direction.DOWN);
        scene.idle(31);
        scene.world().moveSection(nozzle, DOCK_DROP, 12);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_ALONE));
        scene.idle(86);

        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_ALONE));
        scene.idle(70);

        scene.world().setBlock(SOCKET_MOUNT, AllBlocks.FLUID_TANK.getDefaultState(), true);
        scene.idle(16);
        scene.world().modifyBlockEntity(SOCKET_MOUNT, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .fill(new FluidStack(Fluids.WATER, 8000), FluidAction.EXECUTE));
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_5"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_MOUNT));
        scene.idle(70);

        scene.world().showSection(util.select().position(SCAFFOLD), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(LEVER), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(LEVER), Pointing.DOWN, 30)
                .rightClick();
        scene.idle(10);
        scene.world().toggleRedstonePower(util.select().position(LEVER));
        scene.effects().indicateRedstone(LEVER);
        scene.world().moveSection(nozzle, new Vec3(0.0, 1.0, 0.0), 8);
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.nozzle_socket.text_6"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(SOCKET_ALONE));
        scene.idle(96);
    }

    public static void boiler(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "nozzle_socket_boiler", PonderText.get("loconautics.ponder.nozzle_socket_boiler.header"));

        scene.world().showSection(util.select().fromTo(LEGS_FROM, LEGS_TO), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(FIREBOX), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(BODY_FIRST, BODY_LAST), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(BOILER_SOCKET), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(BOILER_SOCKET, state -> state.setValue(BlockStateProperties.OPEN, true), false);
        scene.overlay().showText(90)
                .text(PonderText.get("loconautics.ponder.nozzle_socket_boiler.text_1"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BOILER_SOCKET));
        scene.idle(70);

        ElementLink<WorldSectionElement> nozzle =
                scene.world().showIndependentSection(util.select().position(BOILER_NOZZLE), Direction.DOWN);
        scene.idle(15);
        scene.world().moveSection(nozzle, new Vec3(0.0, -0.3125, 0.0), 12);
        scene.idle(15);
        scene.overlay().showLine(PonderPalette.BLUE, new Vec3(2.5, 4.2, 2.5), new Vec3(2.5, 2.6, 2.5), 60);
        scene.overlay().showText(85)
                .text(PonderText.get("loconautics.ponder.nozzle_socket_boiler.text_2"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BOILER_SOCKET));
        scene.idle(70);

        scene.world().hideIndependentSection(nozzle, Direction.UP);
        scene.idle(21);
        scene.overlay().showOutline(PonderPalette.BLUE, "socket", util.select().position(BOILER_SOCKET), 60);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket_boiler.text_3"))
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(BOILER_SOCKET));
        scene.idle(86);

        scene.overlay().showOutline(PonderPalette.BLUE, "firebox", util.select().position(FIREBOX), 60);
        scene.overlay().showLine(PonderPalette.BLUE, new Vec3(2.5, 3.4, 2.5), new Vec3(1.5, 2.6, 2.5), 60);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket_boiler.text_4"))
                .placeNearTarget()
                .pointAt(util.vector().topOf(FIREBOX));
        scene.idle(86);

        scene.overlay().showOutline(PonderPalette.RED, "body", util.select().fromTo(BODY_FIRST, BODY_LAST), 60);
        scene.overlay().showText(80)
                .text(PonderText.get("loconautics.ponder.nozzle_socket_boiler.text_5"))
                .attachKeyFrame()
                .colored(PonderPalette.RED)
                .placeNearTarget()
                .pointAt(util.vector().topOf(new BlockPos(3, 2, 2)));
        scene.idle(86);
    }

    private static Selection pumpOf(SceneBuildingUtil util) {
        return util.select().position(PUMP);
    }

    private static Selection driveOf(SceneBuildingUtil util) {
        return util.select().position(PUMP_COG).add(util.select().fromTo(PUMP_SHAFT_BASE, PUMP_SHAFT_NEAR));
    }

    // a cogwheel meshing with the pump turns the other way
    private static void pumpSpeed(CreateSceneBuilder scene, Selection pump, Selection drive, float speed) {
        scene.world().setKineticSpeed(pump, speed);
        scene.world().setKineticSpeed(drive, -speed);
    }

    // the rotation comes up through the plate from a cogwheel chain, each cogwheel turns the other way
    private static void showDrive(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.world().restoreBlocks(util.select().position(STAND_COG_LOW));
        scene.world().showSection(util.select().position(STAND_REEL_NEAR), Direction.EAST);
        scene.idle(5);
        scene.world().showSection(util.select().position(STAND_COG_MID), Direction.EAST);
    }

    private static void setSpin(CreateSceneBuilder scene, SceneBuildingUtil util, float rpm) {
        scene.world().setKineticSpeed(util.select().position(STAND).add(util.select().position(STAND_REEL_NEAR))
                .add(util.select().position(STAND_COG_LOW)), rpm);
        scene.world().setKineticSpeed(util.select().position(STAND_COG_MID), -rpm);
    }

    // an empty winch has its own model, it only swaps to the coiled one once a hose is attached
    private static void hosed(CreateSceneBuilder scene, BlockPos winch) {
        scene.world().modifyBlock(winch, state -> state.setValue(HoseWinchBlock.HAS_COIL, true), false);
        coil(scene, winch);
    }

    // the coil only draws while the winch has a strand, so it gets one with no rope points yet
    private static void coil(CreateSceneBuilder scene, BlockPos winch) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("HasStrand", true);
        scene.world().modifyBlockEntity(winch, HoseWinchBlockEntity.class,
                be -> be.readClient(tag, be.getLevel().registryAccess()));
    }

    private static ItemStack hoseItem() {
        return new ItemStack(LoconauticsRegistries.HOSE.get());
    }

    // the winch shows the points it got one tick ago, so the hose end is sent one tick ahead of the nozzle
    private static void drag(CreateSceneBuilder scene, ElementLink<WorldSectionElement> nozzle, Vec3 delta,
                             BlockPos winch, Vec3 from, Vec3 to, float speed, int ticks) {
        scene.world().moveSection(nozzle, delta, ticks);
        for (int i = 1; i <= ticks; i++) {
            hose(scene, winch, from.lerp(to, Math.min(1.0, (double) (i + HOSE_LEAD_TICKS) / ticks)), speed);
            scene.idle(1);
        }
    }

    // the hose between two connectors has no winch to draw it, so the far connector draws these points
    private static java.util.List<Vec3> sagging(Vec3 from, Vec3 to) {
        Vec3 span = to.subtract(from);
        int segments = Math.max(2, (int) Math.ceil(span.length()));
        java.util.List<Vec3> points = new java.util.ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double sag = -0.4 * Math.sin(Math.PI * t) * Math.min(1.0, span.length() / 3.0);
            points.add(new Vec3(from.x + span.x * t, from.y + span.y * t + sag, from.z + span.z * t));
        }
        return points;
    }

    // draws the real hose the winch renders from its synced rope points, a gentle sag between the two ends
    private static void hose(CreateSceneBuilder scene, BlockPos winch, Vec3 end, float speed) {
        Vec3 start = new Vec3(0.5, 0.5, 0.5);
        Vec3 span = end.subtract(winch.getX(), winch.getY(), winch.getZ()).subtract(start);
        int segments = Math.max(2, (int) Math.ceil(span.length()));
        int[] packed = new int[(segments + 1) * 3];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double sag = -0.4 * Math.sin(Math.PI * t) * Math.min(1.0, span.length() / 3.0);
            double y = Math.max(start.y + span.y * t + sag, 1.1 - winch.getY());
            packed[i * 3] = Float.floatToIntBits((float) (start.x + span.x * t));
            packed[i * 3 + 1] = Float.floatToIntBits((float) y);
            packed[i * 3 + 2] = Float.floatToIntBits((float) (start.z + span.z * t));
        }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("HasStrand", true);
        tag.putFloat("Length", (float) span.length());
        tag.putFloat("Speed", speed);
        tag.putIntArray("RopePts", packed);
        scene.world().modifyBlockEntity(winch, HoseWinchBlockEntity.class,
                be -> be.readClient(tag, be.getLevel().registryAccess()));
    }

    // a casing sunk into the plate stays out of sight until the parts that turn it are shown
    private static CreateSceneBuilder open(SceneBuilder builder, String id, String title) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(5);
        return scene;
    }

    // a casing sunk into the plate stays out of sight until the parts that turn it are shown
    private static CreateSceneBuilder open(SceneBuilder builder, String id, String title, BlockPos sunk) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.world().setBlock(sunk, Blocks.SNOW_BLOCK.defaultBlockState(), false);
        scene.showBasePlate();
        scene.idle(5);
        return scene;
    }
}
