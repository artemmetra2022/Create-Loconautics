package com.lycoris.loconautics.content.power;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CatenarySubstationBlock extends RotatedPillarKineticBlock
        implements IBE<CatenarySubstationBlockEntity> {

    public CatenarySubstationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Class<CatenarySubstationBlockEntity> getBlockEntityClass() {
        return CatenarySubstationBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CatenarySubstationBlockEntity> getBlockEntityType() {
        return PowerBlocks.SUBSTATION_BE.get();
    }
}
