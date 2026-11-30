package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.registry.LoconauticsRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;

/** Samples the loaded railway network and updates its detector output without loading chunks. */
public class TrackCircuitDetectorBlockEntity extends BlockEntity {
    private static final int SAMPLE_INTERVAL = 10;
    private boolean firstSample = true;

    public TrackCircuitDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(LoconauticsRegistries.TRACK_CIRCUIT_DETECTOR_BE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TrackCircuitDetectorBlockEntity be) {
        if (!(level instanceof ServerLevel server) || level.isClientSide) return;
        long phase = Math.floorMod(pos.asLong(), SAMPLE_INTERVAL);
        if (!be.firstSample && Math.floorMod(server.getGameTime(), SAMPLE_INTERVAL) != phase) return;
        be.firstSample = false;
        boolean occupied = DispatcherTrackCircuit.occupied(server, pos);
        boolean wasPowered = state.getValue(TrackCircuitDetectorBlock.POWERED);
        if (occupied == wasPowered) return;
        BlockState updated = state.setValue(TrackCircuitDetectorBlock.POWERED, occupied);
        level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        level.updateNeighborsAt(pos, updated.getBlock());
        level.updateNeighbourForOutputSignal(pos, updated.getBlock());
    }
}
