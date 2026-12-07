package com.lycoris.loconautics.client.ponder;

import com.lycoris.loconautics.content.overhead.CatenaryMastBlock;
import com.lycoris.loconautics.content.overhead.OverheadBlocks;
import com.lycoris.loconautics.content.overhead.PantographBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class OverheadScenes {
    private static final BlockPos POLE = new BlockPos(1, 1, 2);
    private static final BlockPos SECOND_POLE = new BlockPos(4, 1, 2);
    private static final BlockPos PANTOGRAPH = new BlockPos(2, 2, 2);
    private static final BlockPos WIRE_ABOVE_PANTOGRAPH = PANTOGRAPH.above(4);
    private static final BlockPos POWER = new BlockPos(1, 1, 2);
    private static final BlockPos SHAFT = new BlockPos(3, 1, 2);
    private static final BlockPos MOTOR = new BlockPos(2, 1, 2);

    private OverheadScenes() { }

    public static void poles(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "overhead_poles", tr("loconautics.ponder.overhead.poles.header"));
        placeMast(scene, POLE, 4, Direction.EAST);
        scene.world().showSection(util.select().fromTo(new BlockPos(1, 1, 2), new BlockPos(1, 4, 2)), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(125)
                .text(tr("loconautics.ponder.overhead.poles.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(1, 3, 2)));
        scene.idle(131);
        scene.overlay().showText(135)
                .text(tr("loconautics.ponder.overhead.poles.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(1, 4, 2)));
        scene.idle(141);
        scene.overlay().showText(145)
                .text(tr("loconautics.ponder.overhead.poles.text_3"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(1, 4, 2)));
        scene.idle(151);
    }

    public static void wire(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "overhead_wire", tr("loconautics.ponder.overhead.wire.header"));
        placeMast(scene, POLE, 4, Direction.EAST);
        placeMast(scene, SECOND_POLE, 4, Direction.WEST);
        for (int x = 2; x <= 3; x++) {
            scene.world().setBlock(new BlockPos(x, 4, 2),
                    OverheadBlocks.WIRE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), false);
        }
        scene.world().showSection(util.select().fromTo(new BlockPos(1, 1, 2), new BlockPos(4, 4, 2)), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100)
                .text(tr("loconautics.ponder.overhead.wire.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(2, 4, 2)));
        scene.idle(106);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.overhead.wire.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(3, 4, 2)));
        scene.idle(86);
    }

    public static void pantograph(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "overhead_pantograph", tr("loconautics.ponder.overhead.pantograph.header"));
        scene.world().setBlock(new BlockPos(2, 1, 2), Blocks.IRON_BLOCK.defaultBlockState(), false);
        scene.world().setBlock(WIRE_ABOVE_PANTOGRAPH, wireState(), false);
        BlockState folded = OverheadBlocks.PANTOGRAPH.get().defaultBlockState();
        scene.world().setBlock(PANTOGRAPH, folded, false);
        scene.world().showSection(util.select().fromTo(PANTOGRAPH.below(), WIRE_ABOVE_PANTOGRAPH), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.overhead.pantograph.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(PANTOGRAPH));
        scene.idle(75);
        scene.world().setBlock(PANTOGRAPH, folded.setValue(PantographBlock.CONTACT, true)
                .setValue(PantographBlock.REACH, 1), false);
        scene.effects().indicateRedstone(PANTOGRAPH);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.overhead.pantograph.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(PANTOGRAPH));
        scene.idle(86);
        scene.overlay().showText(95)
                .text(tr("loconautics.ponder.overhead.pantograph.text_3"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(PANTOGRAPH));
        scene.idle(101);
    }

    public static void motor(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "overhead_electric_motor", tr("loconautics.ponder.overhead.motor.header"));
        BlockState folded = OverheadBlocks.PANTOGRAPH.get().defaultBlockState();
        BlockState raised = folded.setValue(PantographBlock.CONTACT, true).setValue(PantographBlock.REACH, 1);
        var drivetrain = util.select().fromTo(MOTOR, SHAFT);
        var wire = util.select().position(WIRE_ABOVE_PANTOGRAPH);
        scene.world().setBlock(MOTOR, OverheadBlocks.ELECTRIC_MOTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,
                        Direction.EAST), false);
        scene.world().setBlock(SHAFT, AllBlocks.SHAFT.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), false);
        scene.world().setBlock(POWER, Blocks.REDSTONE_BLOCK.defaultBlockState(), false);
        scene.world().setBlock(PANTOGRAPH, folded, false);
        scene.world().setBlock(WIRE_ABOVE_PANTOGRAPH, wireState(), false);
        scene.world().showSection(drivetrain, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
                .text(tr("loconautics.ponder.overhead.motor.text_1"))
                .attachKeyFrame().pointAt(util.vector().topOf(MOTOR));
        scene.idle(100);

        scene.world().showSection(util.select().position(POWER).add(util.select().position(PANTOGRAPH)).add(wire),
                Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(PANTOGRAPH, raised, false);
        scene.world().setKineticSpeed(drivetrain, 256f);
        scene.effects().rotationSpeedIndicator(SHAFT);
        scene.overlay().showText(110)
                .text(tr("loconautics.ponder.overhead.motor.text_2"))
                .attachKeyFrame().pointAt(util.vector().topOf(MOTOR));
        scene.idle(120);

        scene.world().hideSection(wire, Direction.UP);
        scene.world().setBlock(PANTOGRAPH, folded, false);
        scene.world().setKineticSpeed(drivetrain, 0f);
        scene.effects().indicateRedstone(POWER);
        scene.overlay().showText(110)
                .text(tr("loconautics.ponder.overhead.motor.text_3"))
                .attachKeyFrame().pointAt(util.vector().topOf(POWER));
        scene.idle(120);

        scene.world().showSection(wire, Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(PANTOGRAPH, raised, false);
        scene.world().setKineticSpeed(drivetrain, 256f);
        scene.effects().rotationSpeedIndicator(SHAFT);
        scene.overlay().showText(90)
                .text(tr("loconautics.ponder.overhead.motor.text_4"))
                .attachKeyFrame().pointAt(util.vector().topOf(SHAFT));
        scene.idle(100);
    }

    private static BlockState wireState() {
        return OverheadBlocks.WIRE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    }

    private static String tr(String key) {
        return net.minecraft.network.chat.Component.translatable(key).getString();
    }

    private static void placeMast(CreateSceneBuilder scene, BlockPos base, int height, Direction facing) {
        for (int y = 0; y < height; y++) {
            CatenaryMastBlock.Part part = y == 0 ? CatenaryMastBlock.Part.BASE
                    : y == height - 1 ? CatenaryMastBlock.Part.HEAD : CatenaryMastBlock.Part.SHAFT;
            scene.world().setBlock(base.above(y), OverheadBlocks.MAST.get().defaultBlockState()
                    .setValue(CatenaryMastBlock.PART, part).setValue(CatenaryMastBlock.FACING, facing), false);
        }
    }

    private static CreateSceneBuilder open(SceneBuilder builder, String id, String title) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 6);
        scene.scaleSceneView(0.78f);
        scene.showBasePlate();
        scene.idle(5);
        return scene;
    }
}
