package com.lycoris.loconautics.content.overhead;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class OverheadWireBlock extends RotatedPillarBlock {

    private static final VoxelShape X_SHAPE = Block.box(0, 14, 7, 16, 15, 9);
    private static final VoxelShape Z_SHAPE = Block.box(7, 14, 0, 9, 15, 16);

    public OverheadWireBlock(Properties properties) { super(properties); }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        Direction.Axis axis = context.getHorizontalDirection().getAxis();
        return defaultBlockState().setValue(AXIS, axis);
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

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    /**
     * Only this block is live. The catenary masts, poles and pantographs use their
     * own blocks and never reach this handler, so standing on a mast stays safe.
     */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !(entity instanceof Player player) || !player.isAlive()
                || player.isCreative() || player.isSpectator()
                || player.getAbilities().invulnerable) {
            return;
        }

        AABB wire = getShape(state, level, pos, CollisionContext.of(entity)).bounds().move(pos);
        if (!player.getBoundingBox().intersects(wire)) {
            return;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // A section that is dead, isolated or tripped must be safe to touch.
        if (!com.lycoris.loconautics.content.power.CatenaryGrid.isEnergized(serverLevel, pos)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = wire.minY;
        double z = pos.getZ() + 0.5;
        serverLevel.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT,
                SoundSource.BLOCKS, 0.9f, 1.6f);
        serverLevel.sendParticles(ParticleTypes.CRIT, x, y, z, 14, 0.35, 0.2, 0.35, 0.5);
        serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, 5, 0.2, 0.2, 0.2, 0.02);
        // Health + absorption plus a margin: enough to kill through armour or
        // resistance without risking an overflow in the damage pipeline.
        player.hurt(CatenaryShockDamage.of(serverLevel),
                player.getHealth() + player.getAbsorptionAmount() + 1000.0f);
    }
}
