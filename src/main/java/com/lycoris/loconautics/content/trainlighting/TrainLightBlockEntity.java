package com.lycoris.loconautics.content.trainlighting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A mounting plate that carries up to four small lamps in a 2x2 grid.
 *
 * The sockets live here rather than in the blockstate on purpose: four slots with
 * three lamp kinds and a lit flag each would be several thousand blockstates. A
 * block entity keeps it at eight and lets the renderer draw whatever is fitted.
 */
public final class TrainLightBlockEntity extends BlockEntity {
    public static final int SOCKETS = 4;

    /** What is screwed into a socket. */
    public enum Lamp {
        EMPTY,
        HEADLIGHT,
        WHITE_MARKER,
        RED_MARKER;

        public Lamp next() {
            return switch (this) {
                case EMPTY -> HEADLIGHT;
                case HEADLIGHT -> WHITE_MARKER;
                case WHITE_MARKER -> RED_MARKER;
                case RED_MARKER -> HEADLIGHT;
            };
        }

        public boolean isMarker() {
            return this == WHITE_MARKER || this == RED_MARKER;
        }
    }

    private final Lamp[] lamps = {Lamp.EMPTY, Lamp.EMPTY, Lamp.EMPTY, Lamp.EMPTY};
    private final boolean[] lit = new boolean[SOCKETS];

    public TrainLightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Lamp lamp(int socket) {
        return lamps[socket];
    }

    public boolean isLit(int socket) {
        return lit[socket];
    }

    public boolean anyLit() {
        for (int i = 0; i < SOCKETS; i++) {
            if (lamps[i] != Lamp.EMPTY && lit[i]) return true;
        }
        return false;
    }

    public boolean hasRoom() {
        for (Lamp lamp : lamps) {
            if (lamp == Lamp.EMPTY) return true;
        }
        return false;
    }

    public void setLamp(int socket, Lamp lamp) {
        if (lamps[socket] == lamp) return;
        lamps[socket] = lamp;
        if (lamp == Lamp.EMPTY) lit[socket] = false;
        changed();
    }

    public void setLit(int socket, boolean value) {
        if (lamps[socket] == Lamp.EMPTY || lit[socket] == value) return;
        lit[socket] = value;
        changed();
    }

    public void setLitAll(boolean value) {
        boolean touched = false;
        for (int i = 0; i < SOCKETS; i++) {
            if (lamps[i] == Lamp.EMPTY || lit[i] == value) continue;
            lit[i] = value;
            touched = true;
        }
        if (touched) changed();
    }

    private void changed() {
        setChanged();
        if (level == null) return;
        if (!level.isClientSide) {
            // Keep the block light in step with the sockets. lightLevel can only read the
            // blockstate, so the derived "anything on" flag has to live there.
            BlockState state = getBlockState();
            boolean any = anyLit();
            if (state.getValue(TrainLightBlock.LIT) != any) {
                level.setBlock(worldPosition, state.setValue(TrainLightBlock.LIT, any), Block.UPDATE_ALL);
            }
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        byte[] packed = new byte[SOCKETS * 2];
        for (int i = 0; i < SOCKETS; i++) {
            packed[i * 2] = (byte) lamps[i].ordinal();
            packed[i * 2 + 1] = (byte) (lit[i] ? 1 : 0);
        }
        tag.putByteArray("Sockets", packed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        byte[] packed = tag.getByteArray("Sockets");
        Lamp[] values = Lamp.values();
        for (int i = 0; i < SOCKETS; i++) {
            if (packed.length < (i + 1) * 2) {
                lamps[i] = Lamp.EMPTY;
                lit[i] = false;
                continue;
            }
            int ordinal = packed[i * 2] & 0xFF;
            lamps[i] = ordinal < values.length ? values[ordinal] : Lamp.EMPTY;
            lit[i] = packed[i * 2 + 1] != 0;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
