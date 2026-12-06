package com.lycoris.loconautics.content.railway;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * StairBlock's constructor is protected and takes a base state, while the
 * codec machinery expects a constructor that only takes block properties.
 * This small subclass bridges the two so the stairs can live in the deferred
 * register like every other block.
 */
public class PlatformStairsBlock extends StairBlock {

    public static final MapCodec<PlatformStairsBlock> CODEC = simpleCodec(PlatformStairsBlock::new);

    public PlatformStairsBlock(Properties properties) {
        super(Blocks.STONE_BRICKS.defaultBlockState(), properties);
    }

    @Override
    protected MapCodec<? extends StairBlock> codec() {
        return CODEC;
    }
}
