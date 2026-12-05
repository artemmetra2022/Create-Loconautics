package com.lycoris.loconautics.content.overhead;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class ElectricTractionMotorBlockEntity extends GeneratingKineticBlockEntity
        implements IHaveGoggleInformation {

    private static final float MAX_RPM = 256f;
    private static final float STRESS_PER_RPM = 0.5f;
    /** There is no simulated grid yet, so the draw is derived from speed and contact. */
    private static final float MAX_CURRENT_A = 900f;
    private static final float IDLE_CURRENT_A = 60f;

    private int inputSignal;
    private float outputRpm;
    private float currentA;
    private boolean catenaryContact;

    public ElectricTractionMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;

        int signal = level.getBestNeighborSignal(worldPosition);
        float rpm = signal == 0 ? 0f : MAX_RPM * signal / 15f;
        refreshElectrical(rpm);
        if (signal == inputSignal && rpm == outputRpm) return;

        inputSignal = signal;
        outputRpm = rpm;
        updateGeneratedRotation();
        sendData();
        setChanged();
    }

    /** A pantograph on this carriage must actually touch the wire for current to flow. */
    private void refreshElectrical(float rpm) {
        SubLevel sub = Sable.HELPER.getContaining(this);
        boolean contact = false;
        if (sub instanceof ServerSubLevel serverSub && !serverSub.isRemoved()) {
            for (PantographBlockEntity pantograph
                    : SubLevelBlocks.findAllCached(serverSub, PantographBlockEntity.class)) {
                if (pantograph.hasContact()) {
                    contact = true;
                    break;
                }
            }
        }
        float amps = contact ? IDLE_CURRENT_A + rpm / MAX_RPM * (MAX_CURRENT_A - IDLE_CURRENT_A) : 0f;
        if (contact == catenaryContact && Math.abs(amps - currentA) < 1f) {
            return;
        }
        catenaryContact = contact;
        currentA = amps;
        sendData();
    }

    public float getCurrentA() {
        return currentA;
    }

    public float getCurrentFraction() {
        return currentA / MAX_CURRENT_A;
    }

    public boolean hasCatenaryContact() {
        return catenaryContact;
    }

    @Override
    public float getGeneratedSpeed() {
        if (outputRpm <= 0f) return 0f;
        Direction facing = getBlockState().getValue(ElectricTractionMotorBlock.HORIZONTAL_FACING);
        return convertToDirection(outputRpm, facing);
    }

    @Override
    public float calculateAddedStressCapacity() {
        return outputRpm * STRESS_PER_RPM;
    }

    public boolean isPowered() {
        return outputRpm > 0f;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.translatable("gui.goggles.loconautics_electric_motor")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(isPowered()
                        ? "gui.goggles.loconautics_electric_motor_running"
                        : "gui.goggles.loconautics_electric_motor_stopped",
                Math.round(outputRpm), inputSignal)
                .withStyle(isPowered() ? ChatFormatting.GREEN : ChatFormatting.RED));
        tooltip.add(Component.translatable("gui.goggles.loconautics_electric_motor_current",
                        String.format(java.util.Locale.ROOT, "%.0f A", currentA))
                .withStyle(catenaryContact ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("CurrentA", currentA);
        tag.putBoolean("CatenaryContact", catenaryContact);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        currentA = tag.getFloat("CurrentA");
        catenaryContact = tag.getBoolean("CatenaryContact");
    }
}
