package com.lycoris.loconautics.content.power;

import com.lycoris.loconautics.common.advancement.TrainAdvancements;
import com.lycoris.loconautics.content.overhead.OverheadBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places a section insulator directly into a contact wire. Right-clicking the
 * wire replaces that cell, keeping the wire axis, which is much less fiddly than
 * breaking the wire first and hoping the new block lines up.
 */
public class SectionInsulatorItem extends BlockItem {

    public SectionInsulatorItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState target = level.getBlockState(pos);
        if (!target.is(OverheadBlocks.WIRE.get())) {
            return super.useOn(context);
        }

        if (!level.isClientSide) {
            Direction.Axis axis = target.getValue(RotatedPillarBlock.AXIS);
            level.setBlock(pos, getBlock().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, axis), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.6f, 1.4f);
            if (context.getPlayer() instanceof ServerPlayer player) {
                TrainAdvancements.sectionInsulated(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
