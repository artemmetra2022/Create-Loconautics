package com.lycoris.loconautics.content.railway;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * The coping stone along the platform edge. Its {@code FACING} points at the
 * track: that is where the white safety line and the tactile strip are drawn,
 * so the line ends up on the side passengers must not step over.
 */
public class PlatformEdgeBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<PlatformEdgeBlock> CODEC = simpleCodec(PlatformEdgeBlock::new);

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    public PlatformEdgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // you place the coping while standing on the platform looking at the
        // track, so the line belongs on the side you are looking towards
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }
}
