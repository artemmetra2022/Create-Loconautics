package com.lycoris.loconautics.content.railway;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A level-crossing barrier. Redstone lowers the arm across the road and raises
 * it again when the signal clears. FACING is the direction the arm points.
 */
public class CrossingBarrierBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<CrossingBarrierBlock> CODEC = simpleCodec(CrossingBarrierBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape POST = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape ARM_UP = Block.box(6, 12, 6, 10, 23, 10);
    private static final VoxelShape ARM_NORTH = Block.box(6, 8, 0, 10, 11, 10);
    private static final VoxelShape ARM_EAST = Block.box(6, 8, 6, 16, 11, 10);
    private static final VoxelShape ARM_SOUTH = Block.box(6, 8, 6, 10, 11, 16);
    private static final VoxelShape ARM_WEST = Block.box(0, 8, 6, 10, 11, 10);

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    public CrossingBarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        boolean powered = context.getLevel().getBestNeighborSignal(pos) > 0;
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(POWERED, powered);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) {
            return;
        }
        boolean powered = level.getBestNeighborSignal(pos) > 0;
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS,
                    0.5f, powered ? 0.7f : 0.9f);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape arm;
        if (!state.getValue(POWERED)) {
            arm = ARM_UP;
        } else {
            arm = switch (state.getValue(FACING)) {
                case EAST -> ARM_EAST;
                case SOUTH -> ARM_SOUTH;
                case WEST -> ARM_WEST;
                default -> ARM_NORTH;
            };
        }
        return Shapes.or(POST, arm);
    }
}
