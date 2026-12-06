package com.lycoris.loconautics.content.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ceramic section insulator that sits in a wire run and splits it into two
 * electrical sections. The grid walks through it for rendering but does not
 * expand past it, so each side is fed independently.
 */
public class CatenarySectionInsulatorBlock extends RotatedPillarBlock {

    private static final VoxelShape X_SHAPE = Shapes.or(
            Block.box(0, 14, 7, 16, 15, 9),
            Block.box(5, 13, 6, 11, 16, 10),
            Block.box(6, 12.5, 6.5, 10, 16.5, 9.5));
    private static final VoxelShape Z_SHAPE = Shapes.or(
            Block.box(7, 14, 0, 9, 15, 16),
            Block.box(6, 13, 5, 10, 16, 11),
            Block.box(6.5, 12.5, 6, 9.5, 16.5, 10));

    public CatenarySectionInsulatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                        CollisionContext context) {
        return Shapes.empty();
    }
}
