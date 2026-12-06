package com.lycoris.loconautics.client.ponder;

import com.lycoris.loconautics.content.overhead.OverheadBlocks;
import com.lycoris.loconautics.content.overhead.PantographBlock;
import com.lycoris.loconautics.content.power.PowerBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;

public final class PowerScenes {

    private static final BlockPos SUBSTATION = new BlockPos(2, 3, 2);
    private static final BlockPos WIRE_A = new BlockPos(2, 4, 2);
    private static final BlockPos WIRE_B = new BlockPos(3, 4, 2);
    private static final BlockPos INSULATOR = new BlockPos(2, 4, 2);
    private static final BlockPos PANTOGRAPH = new BlockPos(2, 1, 2);
    private static final BlockPos MOTOR = new BlockPos(3, 1, 2);

    private PowerScenes() {
    }

    public static void substation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "power_substation",
                tr("loconautics.ponder.power.substation.header"));
        clear(scene);
        scene.world().setBlock(SUBSTATION, PowerBlocks.SUBSTATION.get().defaultBlockState(), false);
        scene.world().setBlock(WIRE_A, wire(), false);
        scene.world().setBlock(WIRE_B, wire(), false);
        scene.world().showSection(util.select().fromTo(new BlockPos(2, 3, 2), new BlockPos(3, 4, 2)),
                Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.power.substation.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(SUBSTATION));
        scene.idle(90);

        scene.world().setKineticSpeed(util.select().position(SUBSTATION), 64);
        scene.effects().rotationSpeedIndicator(SUBSTATION);
        scene.idle(10);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.power.substation.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(SUBSTATION));
        scene.idle(90);

        scene.overlay().showText(85)
                .text(tr("loconautics.ponder.power.substation.text_3"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(WIRE_B));
        scene.idle(95);
    }

    public static void insulator(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "power_insulator",
                tr("loconautics.ponder.power.insulator.header"));
        clear(scene);
        for (int x = 1; x <= 4; x++) {
            scene.world().setBlock(new BlockPos(x, 4, 2), wire(), false);
        }
        scene.world().showSection(util.select().fromTo(new BlockPos(1, 4, 2), new BlockPos(4, 4, 2)),
                Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.power.insulator.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(new BlockPos(1, 4, 2)));
        scene.idle(90);

        scene.world().setBlock(INSULATOR, PowerBlocks.SECTION_INSULATOR.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), false);
        scene.idle(10);
        scene.overlay().showText(85)
                .text(tr("loconautics.ponder.power.insulator.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(INSULATOR));
        scene.idle(95);
    }

    public static void grid(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = open(builder, "power_grid",
                tr("loconautics.ponder.power.grid.header"));
        clear(scene);
        scene.world().setBlock(SUBSTATION, PowerBlocks.SUBSTATION.get().defaultBlockState(), false);
        scene.world().setBlock(WIRE_A, wire(), false);
        scene.world().setBlock(WIRE_B, wire(), false);
        scene.world().setBlock(PANTOGRAPH, OverheadBlocks.PANTOGRAPH.get().defaultBlockState()
                .setValue(PantographBlock.CONTACT, true)
                .setValue(PantographBlock.REACH, 1), false);
        scene.world().setBlock(MOTOR, OverheadBlocks.ELECTRIC_MOTOR.get().defaultBlockState(), false);
        scene.world().showSection(util.select().fromTo(new BlockPos(2, 1, 2), new BlockPos(3, 4, 2)),
                Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(SUBSTATION), 64);
        scene.idle(15);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.power.grid.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(SUBSTATION));
        scene.idle(90);
        scene.overlay().showText(80)
                .text(tr("loconautics.ponder.power.grid.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(PANTOGRAPH));
        scene.idle(90);
        scene.overlay().showText(85)
                .text(tr("loconautics.ponder.power.grid.text_3"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(MOTOR));
        scene.idle(95);
    }

    private static net.minecraft.world.level.block.state.BlockState wire() {
        return OverheadBlocks.WIRE.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
    }

    private static void clear(CreateSceneBuilder scene) {
        for (int x = 0; x <= 5; x++)
            for (int y = 0; y <= 5; y++)
                for (int z = 0; z <= 5; z++)
                    scene.world().setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
    }

    private static String tr(String key) {
        return net.minecraft.network.chat.Component.translatable(key).getString();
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
