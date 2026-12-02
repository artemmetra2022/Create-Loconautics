package com.lycoris.loconautics.content.trainlighting;

import com.lycoris.loconautics.network.packets.train.TrainLightingRequestPacket;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class TrainLightingClientHandler {
    public static final KeyMapping CYCLE_HEADLIGHT = new KeyMapping(
            "key.loconautics.train_lighting_headlight", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.loconautics");
    public static final KeyMapping CYCLE_BUFFERS = new KeyMapping(
            "key.loconautics.train_lighting_buffers", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.loconautics");

    private TrainLightingClientHandler() {}

    public static void onKeyInput(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) return;
        if (CYCLE_HEADLIGHT.matches(event.getKey(), event.getScanCode())) cycle(true);
        else if (CYCLE_BUFFERS.matches(event.getKey(), event.getScanCode())) cycle(false);
    }

    private static void cycle(boolean cycleHeadlight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        ClientSubLevel sub = Sable.HELPER.getContainingClient(mc.player.blockPosition());
        if (sub == null || sub.isRemoved() || !SableTrainClientRegistry.isTrain(sub.getUniqueId())) {
            mc.player.displayClientMessage(Component.translatable("message.loconautics.train_lighting.not_on_train"), true);
            return;
        }
        TrainLightingClientState.State old = TrainLightingClientState.get(sub.getUniqueId());
        int headlightMode = old.headlightMode();
        int buffers = old.bufferMode();
        if (cycleHeadlight) headlightMode = (headlightMode + 1) % 3;
        else buffers = (buffers + 1) % 4;
        TrainLightingClientState.put(sub.getUniqueId(), headlightMode, buffers);
        PacketDistributor.sendToServer(new TrainLightingRequestPacket(sub.getUniqueId(), headlightMode, buffers));
    }
}
