package com.lycoris.loconautics.client.ponder;

import com.lycoris.loconautics.content.dispatcher.TrackCircuitDetectorBlock;
import com.lycoris.loconautics.registry.LoconauticsRegistries;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

/** Ponder introduction to the dispatcher console. */
public final class DispatcherScenes {
    private static final BlockPos CONSOLE = new BlockPos(2, 1, 2);

    private DispatcherScenes() {
    }

    public static void overview(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("dispatcher", tr("loconautics.ponder.dispatcher.header"));
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().setBlock(CONSOLE, LoconauticsRegistries.DISPATCHER.get().defaultBlockState(), false);
        scene.world().showSection(util.select().position(CONSOLE), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().centerOf(CONSOLE), Pointing.DOWN, 35).rightClick();
        scene.idle(12);
        scene.overlay().showText(95)
                .text(tr("loconautics.ponder.dispatcher.text_1"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(105);
        scene.overlay().showText(100)
                .text(tr("loconautics.ponder.dispatcher.text_2"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(110);
        scene.overlay().showText(115)
                .text(tr("loconautics.ponder.dispatcher.text_3"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(121);
        scene.overlay().showText(140)
                .text(tr("loconautics.ponder.dispatcher.text_4"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(146);
        scene.overlay().showText(120)
                .text(tr("loconautics.ponder.dispatcher.text_5"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(126);
        scene.overlay().showText(110)
                .text(tr("loconautics.ponder.dispatcher.text_6"))
                .attachKeyFrame().placeNearTarget()
                .pointAt(util.vector().topOf(CONSOLE));
        scene.idle(120);
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }

    public static void signalBox(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("dispatcher_signal_box", tr("loconautics.ponder.dispatcher_signal_box.header"));
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().setBlock(CONSOLE, LoconauticsRegistries.DISPATCHER_SIGNAL_BOX.get().defaultBlockState(), false);
        scene.world().showSection(util.select().position(CONSOLE), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().centerOf(CONSOLE), Pointing.DOWN, 35).rightClick();
        scene.idle(12);
        scene.overlay().showText(110).text(tr("loconautics.ponder.dispatcher_signal_box.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(CONSOLE));
        scene.idle(116);
        scene.overlay().showText(100).text(tr("loconautics.ponder.dispatcher_signal_box.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(CONSOLE));
        scene.idle(110);
    }

    public static void trackCircuitDetector(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("track_circuit_detector", tr("loconautics.ponder.track_circuit_detector.header"));
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.85f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(0, 1, 1, 4, 1, 1), Direction.DOWN);
        scene.idle(5);
        scene.world().setBlock(CONSOLE, LoconauticsRegistries.TRACK_CIRCUIT_DETECTOR.get().defaultBlockState(), false);
        scene.world().showSection(util.select().position(CONSOLE), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100).text(tr("loconautics.ponder.track_circuit_detector.text_1"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(CONSOLE));
        scene.idle(110);
        scene.world().modifyBlocks(util.select().position(CONSOLE),
                state -> state.setValue(TrackCircuitDetectorBlock.POWERED, true), false);
        scene.effects().indicateRedstone(CONSOLE);
        scene.overlay().showText(100).text(tr("loconautics.ponder.track_circuit_detector.text_2"))
                .attachKeyFrame().placeNearTarget().pointAt(util.vector().topOf(CONSOLE));
        scene.idle(110);

        scene.world().modifyBlocks(util.select().position(CONSOLE),
                state -> state.setValue(TrackCircuitDetectorBlock.POWERED, false), false);
        scene.overlay().showText(100).text(tr("loconautics.ponder.track_circuit_detector.text_3"))
                .attachKeyFrame().pointAt(util.vector().topOf(CONSOLE));
        scene.idle(110);
    }
}
