package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.client.LoconauticsPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws the fittings of a lighting plate.
 *
 * Each socket renders the same small lamp model, shifted by its quarter-block offset
 * and rotated with the plate. Keeping the lamps out of the blockstate is what allows
 * four independent fittings, each with its own kind and lit state, in one block.
 */
public class TrainLightRenderer implements BlockEntityRenderer<TrainLightBlockEntity> {

    public TrainLightRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TrainLightBlockEntity be, float partialTicks, PoseStack ps,
                       MultiBufferSource bufferSource, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof TrainLightBlock)) return;

        float yaw = TrainLightBlock.yawFor(state.getValue(TrainLightBlock.FACING));
        VertexConsumer cutout = bufferSource.getBuffer(RenderType.cutoutMipped());

        ps.pushPose();
        ps.translate(0.5f, 0.5f, 0.5f);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.translate(-0.5f, -0.5f, -0.5f);

        for (int socket = 0; socket < TrainLightBlockEntity.SOCKETS; socket++) {
            TrainLightBlockEntity.Lamp lamp = be.lamp(socket);
            if (lamp == TrainLightBlockEntity.Lamp.EMPTY) continue;
            boolean lit = be.isLit(socket);

            ps.pushPose();
            ps.translate(TrainLightBlock.socketOffsetX(socket), TrainLightBlock.socketOffsetY(socket), 0.0f);
            CachedBuffers.partial(modelFor(lamp, lit), state).light(light).renderInto(ps, cutout);
            if (lamp == TrainLightBlockEntity.Lamp.HEADLIGHT && lit) {
                CachedBuffers.partial(LoconauticsPartialModels.LAMP_BEAM, state)
                        .light(light)
                        .renderInto(ps, bufferSource.getBuffer(RenderType.translucent()));
            }
            ps.popPose();
        }

        ps.popPose();
    }

    private static PartialModel modelFor(TrainLightBlockEntity.Lamp lamp, boolean lit) {
        return switch (lamp) {
            case HEADLIGHT -> lit
                    ? LoconauticsPartialModels.LAMP_HEADLIGHT_ON
                    : LoconauticsPartialModels.LAMP_HEADLIGHT_OFF;
            case WHITE_MARKER -> lit
                    ? LoconauticsPartialModels.LAMP_WHITE_ON
                    : LoconauticsPartialModels.LAMP_WHITE_OFF;
            case RED_MARKER -> lit
                    ? LoconauticsPartialModels.LAMP_RED_ON
                    : LoconauticsPartialModels.LAMP_RED_OFF;
            case EMPTY -> LoconauticsPartialModels.LAMP_HEADLIGHT_OFF;
        };
    }
}
