package com.lycoris.loconautics.content.trainlighting;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LevelReader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A slim vertical mounting rail. Stack up to four segments to form a clean
 * four-position column; lamp modules remain separate blocks mounted in front.
 */
public final class TrainLightMountBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TrainLightMountBlock> CODEC = simpleCodec(TrainLightMountBlock::new);
    private static final VoxelShape NORTH = Shapes.or(
            Block.box(0, 0, 0, 16, 16, 2),
            Block.box(0, 0, 2, 2, 16, 16),
            Block.box(14, 0, 2, 16, 16, 16));

    public TrainLightMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                                  net.minecraft.core.BlockPos pos,
                                  net.minecraft.world.phys.shapes.CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Shapes.or(Shapes.box(0, 0, 14/16.0, 1, 1, 1), Shapes.box(0, 0, 0, 2/16.0, 1, 14/16.0), Shapes.box(14/16.0, 0, 0, 1, 1, 14/16.0));
            case EAST -> Shapes.or(Shapes.box(14/16.0, 0, 0, 1, 1, 1), Shapes.box(0, 0, 0, 14/16.0, 1, 2/16.0), Shapes.box(0, 0, 14/16.0, 14/16.0, 1, 1));
            case WEST -> Shapes.or(Shapes.box(0, 0, 0, 2/16.0, 1, 1), Shapes.box(2/16.0, 0, 0, 1, 1, 2/16.0), Shapes.box(2/16.0, 0, 14/16.0, 1, 1, 1));
            default -> NORTH;
        };
    }
}
