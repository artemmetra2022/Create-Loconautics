package com.lycoris.loconautics.content.analogcontroller;

import com.lycoris.loconautics.network.packets.analogcontroller.AnalogControllerInputPacket;
import com.simibubi.create.foundation.utility.ControlsUtil;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashSet;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public class AnalogControllerClientHandler {

    private static final int PACKET_RATE = 5;

    private static BlockPos mountedPos;
    private static int currentlyPressedMask;
    private static int packetCooldown;
    private static final int KEY_COUNT = 7;



    public static void startControlling(BlockPos pos) {
        mountedPos = pos;
        currentlyPressedMask = 0;
        packetCooldown = 0;
        Minecraft.getInstance().player.displayClientMessage(
                Component.translatable("block.loconautics.analog_controller.start"),
                true
        );
    }

    public static void stopControllingClient() {
        if (mountedPos == null) return;
        CatnipServices.NETWORK.sendToServer(
                new com.lycoris.loconautics.network.packets.analogcontroller.AnalogControllerDismountPacket(mountedPos)
        );
        stopControlling();
    }

    public static void stopControlling() {
        if (mountedPos == null) return;

        ControlsUtil.getControls().forEach(kb -> kb.setDown(ControlsUtil.isActuallyPressed(kb)));

        if (currentlyPressedMask != 0) {
            CatnipServices.NETWORK.sendToServer(
                    new AnalogControllerInputPacket(keysForMask(currentlyPressedMask), false, mountedPos)
            );
        }

        Minecraft.getInstance().player.displayClientMessage(
                Component.translatable("block.loconautics.analog_controller.stop"),
                true
        );

        mountedPos = null;
        currentlyPressedMask = 0;
        packetCooldown = 0;
    }

    // no packets here, the server already dropped the driver when the world went away
    public static void clear() {
        mountedPos = null;
        currentlyPressedMask = 0;
        packetCooldown = 0;
    }

    public static boolean isControlling() {
        return mountedPos != null;
    }

    public static BlockPos getMountedPos() {
        return mountedPos;
    }

    public static AnalogControllerBlockEntity resolveMountedBlockEntity() {
        if (mountedPos == null) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (mc.level.getBlockEntity(mountedPos) instanceof AnalogControllerBlockEntity hostBe) {
            return hostBe;
        }
        dev.ryanhcode.sable.sublevel.ClientSubLevel sub =
                dev.ryanhcode.sable.Sable.HELPER.getContainingClient(mountedPos);
        if (sub != null && sub.getLevel().getBlockEntity(mountedPos) instanceof AnalogControllerBlockEntity subBe) {
            return subBe;
        }
        return null;
    }

    private static com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry.TrainMarker trainOf(
            AnalogControllerBlockEntity be) {
        dev.ryanhcode.sable.sublevel.ClientSubLevel sub =
                dev.ryanhcode.sable.Sable.HELPER.getContainingClient(be.getBlockPos());
        return sub == null ? null : com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry.get(sub.getUniqueId());
    }

    private static double powerRatio(AnalogControllerBlockEntity be) {
        return Math.max(0, be.getCurrentPower()) / 15.0;
    }

    public static double speedBarRatio(AnalogControllerBlockEntity be) {
        var marker = trainOf(be);
        return marker == null ? powerRatio(be) : (int) (speedFraction(marker.speed(), marker) * 18) / 18.0;
    }

    public static boolean onTrain(AnalogControllerBlockEntity be) {
        return trainOf(be) != null;
    }

    public static double idleRatio(AnalogControllerBlockEntity be) {
        return trainOf(be) == null ? powerRatio(be) : 0.0;
    }

    public static double speedFraction(double speed,
                                       com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry.TrainMarker marker) {
        double top = marker != null && marker.topSpeed() > 0.0
                ? marker.topSpeed() : com.lycoris.loconautics.trainphysics.drive.TrainPropulsion.bearingAxleCapBpt();
        return top <= 0.0 ? 0.0 : Math.min(1.0, Math.abs(speed) / top);
    }

    private static int readPressedMask(long window) {
        net.minecraft.client.Options options = Minecraft.getInstance().options;
        int mask = 0;
        if (isBoundKeyDown(window, options.keyUp)) mask |= 1;
        if (isBoundKeyDown(window, options.keyDown)) mask |= 1 << 1;
        if (isBoundKeyDown(window, options.keyLeft)) mask |= 1 << 2;
        if (isBoundKeyDown(window, options.keyRight)) mask |= 1 << 3;
        if (isBoundKeyDown(window, options.keyJump)) mask |= 1 << 4;
        if (isBoundKeyDown(window, options.keyShift)) mask |= 1 << 5;
        if (isBoundKeyDown(window, options.keySprint)) mask |= 1 << 6;
        return mask;
    }

    private static Set<Integer> keysForMask(int mask) {
        HashSet<Integer> keys = new HashSet<>(Integer.bitCount(mask));
        for (int i = 0; i < KEY_COUNT; i++) {
            if ((mask & (1 << i)) != 0) {
                keys.add(i);
            }
        }
        return Set.copyOf(keys);
    }

    private static boolean isBoundKeyDown(long window, net.minecraft.client.KeyMapping kb) {
        com.mojang.blaze3d.platform.InputConstants.Key key = kb.getKey();
        if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE) {
            return org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, key.getValue())
                    == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        }
        return com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, key.getValue());
    }

    public static void tick() {
        if (mountedPos == null) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.level != null && resolveMountedBlockEntity() == null
                && !(mc.level.getBlockState(mountedPos).getBlock()
                        instanceof com.lycoris.loconautics.content.analogcontroller.AnalogControllerBlock)) {
            stopControlling();
            return;
        }

        long window = mc.getWindow().getWindow();

        int pressedMask = readPressedMask(window);
        int newMask = pressedMask & ~currentlyPressedMask;
        int releasedMask = currentlyPressedMask & ~pressedMask;

        if (releasedMask != 0) {
            CatnipServices.NETWORK.sendToServer(
                    new AnalogControllerInputPacket(keysForMask(releasedMask), false, mountedPos)
            );
        }

        if (newMask != 0) {
            CatnipServices.NETWORK.sendToServer(
                    new AnalogControllerInputPacket(keysForMask(newMask), true, mountedPos)
            );
            packetCooldown = PACKET_RATE;
        }

        if (packetCooldown <= 0 && pressedMask != 0) {
            CatnipServices.NETWORK.sendToServer(
                    new AnalogControllerInputPacket(keysForMask(pressedMask), true, mountedPos)
            );
            packetCooldown = PACKET_RATE;
        }

        if (packetCooldown > 0) packetCooldown--;

        currentlyPressedMask = pressedMask;

        ControlsUtil.getControls().forEach(kb -> kb.setDown(false));
    }
}