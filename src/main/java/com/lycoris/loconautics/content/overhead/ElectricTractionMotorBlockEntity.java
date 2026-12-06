package com.lycoris.loconautics.content.overhead;

import com.lycoris.loconautics.common.sable.SubLevelBlocks;
import com.lycoris.loconautics.content.power.CatenaryGrid;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

public class ElectricTractionMotorBlockEntity extends GeneratingKineticBlockEntity
        implements IHaveGoggleInformation {

    private static final float MAX_RPM = 256f;
    private static final float STRESS_PER_RPM = 0.5f;
    private static final float MAX_CURRENT_A = 900f;
    private static final float IDLE_CURRENT_A = 60f;

    private int inputSignal;
    private float commandedRpm;
    private float outputRpm;
    private float currentA;
    private float voltageRatio = 1f;
    private boolean catenaryContact;
    private boolean registered;

    public ElectricTractionMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) return;

        if (!registered) {
            registered = true;
            CatenaryGrid.registerConsumer(server, this);
        }

        int signal = level.getBestNeighborSignal(worldPosition);
        float commanded = signal == 0 ? 0f : MAX_RPM * signal / 15f;
        BlockPos wire = catenaryWirePos();
        // No pantograph on the wire means no power at all, whatever the redstone says.
        float voltage = wire == null ? 0f : CatenaryGrid.voltageAt(server, wire);
        float rpm = commanded * voltage;

        boolean changed = signal != inputSignal
                || Math.abs(commanded - commandedRpm) > 0.001f
                || Math.abs(rpm - outputRpm) > 0.001f
                || Math.abs(voltage - voltageRatio) > 0.001f;
        inputSignal = signal;
        commandedRpm = commanded;
        outputRpm = rpm;
        voltageRatio = voltage;
        catenaryContact = wire != null;
        currentA = voltage * demandedAmps();

        if (!changed) return;
        updateGeneratedRotation();
        sendData();
        setChanged();
    }

    /** The wire cell a pantograph on this carriage is touching, if any. */
    @Nullable
    public BlockPos catenaryWirePos() {
        SubLevel sub = Sable.HELPER.getContaining(this);
        if (!(sub instanceof ServerSubLevel serverSub) || serverSub.isRemoved()) {
            return null;
        }
        for (PantographBlockEntity pantograph
                : SubLevelBlocks.findAllCached(serverSub, PantographBlockEntity.class)) {
            if (pantograph.hasContact()) {
                return pantograph.contactWirePos();
            }
        }
        return null;
    }

    /**
     * Current the motor asks the grid for at full voltage. The grid sums this over
     * a section; a section that cannot supply it sags and then trips.
     */
    public float demandedAmps() {
        if (commandedRpm <= 0f) {
            return 0f;
        }
        return IDLE_CURRENT_A + commandedRpm / MAX_RPM * (MAX_CURRENT_A - IDLE_CURRENT_A);
    }

    public float getCurrentA() {
        return currentA;
    }

    public float getCurrentFraction() {
        return currentA / MAX_CURRENT_A;
    }

    public float getVoltageRatio() {
        return voltageRatio;
    }

    public float getVoltageKv() {
        return voltageRatio * CatenaryGrid.nominalVoltageKv();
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
                        String.format(Locale.ROOT, "%.0f A", currentA))
                .withStyle(catenaryContact ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("gui.goggles.loconautics_electric_motor_voltage",
                        String.format(Locale.ROOT, "%.1f kV", getVoltageKv()))
                .withStyle(voltageRatio > 0.95f ? ChatFormatting.GREEN
                        : voltageRatio > 0.5f ? ChatFormatting.GOLD : ChatFormatting.RED));
        return true;
    }

    @Override
    public void remove() {
        unregister();
        super.remove();
    }

    @Override
    public void onChunkUnloaded() {
        unregister();
        super.onChunkUnloaded();
    }

    private void unregister() {
        if (registered && level instanceof ServerLevel server) {
            CatenaryGrid.unregisterConsumer(server, this);
        }
        registered = false;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("CurrentA", currentA);
        tag.putFloat("VoltageRatio", voltageRatio);
        tag.putBoolean("CatenaryContact", catenaryContact);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        currentA = tag.getFloat("CurrentA");
        voltageRatio = tag.contains("VoltageRatio") ? tag.getFloat("VoltageRatio") : 1f;
        catenaryContact = tag.getBoolean("CatenaryContact");
    }
}
