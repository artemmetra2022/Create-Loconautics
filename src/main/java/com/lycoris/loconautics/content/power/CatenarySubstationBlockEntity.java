package com.lycoris.loconautics.content.power;

import com.lycoris.loconautics.common.advancement.TrainAdvancements;
import com.lycoris.loconautics.config.LoconauticsConfig;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * Trackside feeder substation. Rotation in, catenary current out.
 *
 * <p>The substation does not store energy: its capacity is a direct function of
 * shaft speed, so stopping the shaft de-energises the section it feeds. The grid
 * writes the section load and voltage back into this entity for goggles and gauges.</p>
 */
public class CatenarySubstationBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {

    private static final float REFERENCE_RPM = 256f;
    private static final float SYNC_EPSILON = 0.01f;

    private float capacityA;
    private float demandA;
    private float voltageRatio = 1f;
    private boolean tripped;
    private boolean lockedOut;
    private boolean registered;
    private boolean resetRequested;
    private boolean powerAwarded;

    private float syncedCapacity;
    private float syncedDemand;
    private float syncedVoltage = 1f;
    private boolean syncedTripped;
    private boolean syncedLockedOut;

    public CatenarySubstationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            return;
        }

        if (!registered) {
            registered = true;
            CatenaryGrid.registerSource(server, this);
        }

        float max = LoconauticsConfig.POWER_SUBSTATION_CAPACITY_A.get().floatValue();
        float rpm = Math.abs(getSpeed());
        float nextCapacity = Math.min(max, rpm / REFERENCE_RPM * max);
        if (Math.abs(nextCapacity - capacityA) > 0.001f) {
            capacityA = nextCapacity;
            setChanged();
        }

        CatenaryGrid.tick(server);
        syncDisplay();
    }

    /** Called by the grid after each recompute. */
    public void acceptGrid(float capacityA, float demandA, float voltageRatio,
                           boolean tripped, boolean lockedOut) {
        this.capacityA = capacityA;
        this.demandA = demandA;
        this.voltageRatio = voltageRatio;
        this.tripped = tripped;
        this.lockedOut = lockedOut;
        if (!powerAwarded && voltageRatio > 0.5f && level instanceof ServerLevel server) {
            powerAwarded = true;
            TrainAdvancements.powerOn(server, worldPosition);
        }
    }

    /** Player asked for another attempt after a trip or a lockout. */
    public void requestReset() {
        resetRequested = true;
        setChanged();
    }

    public boolean consumeResetRequest() {
        boolean requested = resetRequested;
        resetRequested = false;
        return requested;
    }

    private void syncDisplay() {
        boolean changed = Math.abs(capacityA - syncedCapacity) >= SYNC_EPSILON
                || Math.abs(demandA - syncedDemand) >= SYNC_EPSILON
                || Math.abs(voltageRatio - syncedVoltage) >= SYNC_EPSILON
                || tripped != syncedTripped
                || lockedOut != syncedLockedOut;
        if (!changed) {
            return;
        }
        syncedCapacity = capacityA;
        syncedDemand = demandA;
        syncedVoltage = voltageRatio;
        syncedTripped = tripped;
        syncedLockedOut = lockedOut;
        setChanged();
        sendData();
        updateBlockLamp();
    }

    private void updateBlockLamp() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        boolean open = tripped || lockedOut;
        if (state.hasProperty(CatenarySubstationBlock.TRIPPED)
                && state.getValue(CatenarySubstationBlock.TRIPPED) != open) {
            level.setBlock(worldPosition, state.setValue(CatenarySubstationBlock.TRIPPED, open),
                    net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }

    public float getCapacityA() {
        return capacityA;
    }

    public float getDemandA() {
        return demandA;
    }

    public float getVoltageRatio() {
        return voltageRatio;
    }

    public float getVoltageKv() {
        return voltageRatio * CatenaryGrid.nominalVoltageKv();
    }

    public boolean isTripped() {
        return tripped || lockedOut;
    }

    public boolean isLockedOut() {
        return lockedOut;
    }

    public float getLoadFraction() {
        return capacityA <= 0f ? 0f : Math.min(1f, demandA / capacityA);
    }

    @Override
    public float calculateStressApplied() {
        if (level == null || level.isClientSide || Math.abs(getSpeed()) <= 0.01f) {
            this.lastStressApplied = 0f;
            return 0f;
        }
        float applied = LoconauticsConfig.POWER_SUBSTATION_SU_IMPACT.get().floatValue();
        this.lastStressApplied = applied;
        return applied;
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        updateStress();
    }

    private void updateStress() {
        if (level == null || level.isClientSide || !hasNetwork()) {
            return;
        }
        getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("loconautics.power_substation.goggles.header")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(" ")
                .append(Component.translatable("loconautics.power_substation.goggles.capacity",
                        String.format(Locale.ROOT, "%,.0f A", capacityA)))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" ")
                .append(Component.translatable("loconautics.power_substation.goggles.demand",
                        String.format(Locale.ROOT, "%,.0f A", demandA)))
                .withStyle(tripped ? ChatFormatting.RED : ChatFormatting.GOLD));
        tooltip.add(Component.literal(" ")
                .append(Component.translatable("loconautics.power_substation.goggles.voltage",
                        String.format(Locale.ROOT, "%.1f kV", getVoltageKv())))
                .withStyle(voltageRatio > 0.95f ? ChatFormatting.GREEN
                        : voltageRatio > 0.5f ? ChatFormatting.GOLD : ChatFormatting.RED));
        String stateKey = lockedOut ? "loconautics.power_substation.goggles.locked_out"
                : tripped ? "loconautics.power_substation.goggles.tripped"
                : "loconautics.power_substation.goggles.online";
        tooltip.add(Component.literal(" ")
                .append(Component.translatable(stateKey))
                .withStyle(tripped || lockedOut ? ChatFormatting.RED : ChatFormatting.GREEN));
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
            CatenaryGrid.unregisterSource(server, this);
        }
        registered = false;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("CapacityA", capacityA);
        tag.putFloat("DemandA", demandA);
        tag.putFloat("VoltageRatio", voltageRatio);
        tag.putBoolean("Tripped", tripped);
        tag.putBoolean("LockedOut", lockedOut);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        capacityA = tag.getFloat("CapacityA");
        demandA = tag.getFloat("DemandA");
        voltageRatio = tag.contains("VoltageRatio") ? tag.getFloat("VoltageRatio") : 1f;
        tripped = tag.getBoolean("Tripped");
        lockedOut = tag.getBoolean("LockedOut");
        syncedCapacity = capacityA;
        syncedDemand = demandA;
        syncedVoltage = voltageRatio;
        syncedTripped = tripped;
        syncedLockedOut = lockedOut;
    }
}
