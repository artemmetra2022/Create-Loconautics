package com.lycoris.loconautics.content.trainlighting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Lightweight train-sublevel anchor for a placed lighting module. */
public final class TrainLightBlockEntity extends BlockEntity {
    public TrainLightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
}
