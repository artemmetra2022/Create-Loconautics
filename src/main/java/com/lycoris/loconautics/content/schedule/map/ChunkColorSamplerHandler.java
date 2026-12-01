package com.lycoris.loconautics.content.schedule.map;

import com.simibubi.create.content.trains.track.ITrackBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

public class ChunkColorSamplerHandler {

    private static final TagKey<Block> CREATE_TRACKS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("create", "tracks"));

    private static ChunkColorSamplerHandler instance;

    public static ChunkColorSamplerHandler get() {
        return instance;
    }

    public ChunkColorSamplerHandler() {
        instance = this;
    }

    private record SampleKey(ResourceKey<Level> dimension, int chunkX, int chunkZ) {}
    private record PendingSample(ServerLevel level, ChunkPos pos, boolean force) {}

    // Chunk load and block events can enqueue the same position repeatedly.
    // Keep only one queued sample per dimension/chunk and upgrade it to forced
    // when a track is changed before the queued sample is processed.
    private final Queue<SampleKey> pending = new ArrayDeque<>();
    private final Map<SampleKey, PendingSample> queuedSamples = new HashMap<>();

    public void forceResample(ServerLevel level, ChunkPos pos) {
        enqueue(level, pos, true);
    }

    private synchronized void enqueue(ServerLevel level, ChunkPos pos, boolean force) {
        SampleKey key = new SampleKey(level.dimension(), pos.x, pos.z);
        PendingSample existing = queuedSamples.get(key);
        if (existing == null) {
            pending.add(key);
            queuedSamples.put(key, new PendingSample(level, pos, force));
        } else if (force && !existing.force()) {
            queuedSamples.put(key, new PendingSample(level, pos, true));
        }
    }

    private synchronized PendingSample pollPending() {
        SampleKey key = pending.poll();
        return key == null ? null : queuedSamples.remove(key);
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        ChunkPos pos = event.getChunk().getPos();
        if (!hasNearbyPlayer(level, pos)) return;

        enqueue(level, pos, false);
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof ITrackBlock) && !state.is(CREATE_TRACKS)) return;
        forceResample(level, new ChunkPos(event.getPos()));
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        // Spread terrain sampling over more ticks to avoid concentrated server
        // tick spikes when a player enters a newly generated area.
        int processed = 0;
        PendingSample sample;
        while (processed < 6 && (sample = pollPending()) != null) {
            processChunk(sample.level(), sample.pos(), sample.force());
            processed++;
        }
    }

    private void processChunk(ServerLevel level, ChunkPos pos, boolean force) {
        if (!force && MapColorStorage.get(level).read(pos.x, pos.z) != null) return;

        if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) return;

        byte[] colors = ChunkMapColorSampler.sample(level, pos);
        MapColorStorage.get(level).write(pos.x, pos.z, colors);
    }

    private boolean hasNearbyPlayer(ServerLevel level, ChunkPos pos) {
        int centerX = pos.getMiddleBlockX();
        int centerZ = pos.getMiddleBlockZ();
        return level.getServer().getPlayerList().getPlayers().stream()
                .filter(p -> p.level() == level)
                .anyMatch(p -> {
                    double dx = p.getX() - centerX;
                    double dz = p.getZ() - centerZ;
                    return dx * dx + dz * dz < 128 * 128;
                });
    }
}
