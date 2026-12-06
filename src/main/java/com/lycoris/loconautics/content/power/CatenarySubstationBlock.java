package com.lycoris.loconautics.content.power;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class CatenarySubstationBlock extends RotatedPillarKineticBlock
        implements IBE<CatenarySubstationBlockEntity> {

    /** True while the section breaker is open or locked out. Drives the red lamp. */
    public static final BooleanProperty TRIPPED = BooleanProperty.create("tripped");

    public CatenarySubstationBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TRIPPED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TRIPPED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof CatenarySubstationBlockEntity be && be.isTripped()) {
            be.requestReset();
            player.displayClientMessage(Component.translatable(
                    "loconautics.power_substation.reset"), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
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
