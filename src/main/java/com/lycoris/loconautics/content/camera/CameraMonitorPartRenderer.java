package com.lycoris.loconautics.content.camera;

import com.lycoris.loconautics.client.LoconauticsPartialModels;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** Renders the monitor housing and the live camera image on its screen. */
public final class CameraMonitorPartRenderer {

    private CameraMonitorPartRenderer() {
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, int packedLight,
                              BlockState panelState, CameraMonitorPart part, float partialTick) {
        CachedBuffers.partial(LoconauticsPartialModels.CAMERA_MONITOR, panelState)
                .light(packedLight).renderInto(pose, buffers.getBuffer(RenderType.cutout()));
        CameraFeedManager.renderMonitor(part.camera(), pose);
    }
}
