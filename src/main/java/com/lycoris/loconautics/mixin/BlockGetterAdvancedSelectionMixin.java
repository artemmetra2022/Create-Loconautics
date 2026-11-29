package com.lycoris.loconautics.mixin;

import de.mrjulsen.paw.config.ModCommonConfig;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Combines Pantographs & Wires' 3x3 block-selection scan with Loconautics' existing
 * oversize picking and cut-through-portal block handling.
 */
@Mixin(value = BlockGetter.class, remap = false)
public interface BlockGetterAdvancedSelectionMixin {

    @Shadow
    static <T, C> T traverseBlocks(Vec3 from, Vec3 to, C context, BiFunction<C, BlockPos, T> tester, Function<C, T> onFail) {
        throw new AssertionError();
    }

    @Shadow BlockState getBlockState(BlockPos pos);
    @Shadow FluidState getFluidState(BlockPos pos);

    @Shadow
    default BlockHitResult clipWithInteractionOverride(Vec3 startVec, Vec3 endVec, BlockPos pos, VoxelShape shape, BlockState state) {
        throw new AssertionError();
    }

    /** @author MrJulsen / Loconautics contributors @reason Adjacent oversized blocks must be targetable. */
    @Overwrite
    default BlockHitResult clip(ClipContext context) {
        if (!ModCommonConfig.SPEC.isLoaded() || !ModCommonConfig.ADVANCED_BLOCK_SELECTION.get()) {
            return (BlockHitResult) traverseBlocks(context.getFrom(), context.getTo(), context, (clipContext, pos) -> {
                BlockGetter getter = (BlockGetter) (Object) this;
                BlockState blockState = getBlockState(pos);
                FluidState fluidState = getFluidState(pos);
                Vec3 from = clipContext.getFrom();
                Vec3 to = clipContext.getTo();
                VoxelShape blockShape = clipContext.getBlockShape(blockState, getter, pos);
                BlockHitResult blockHit = clipWithInteractionOverride(from, to, pos, blockShape, blockState);
                VoxelShape fluidShape = clipContext.getFluidShape(fluidState, getter, pos);
                BlockHitResult fluidHit = fluidShape.clip(from, to, pos);
                double blockDistance = blockHit == null ? Double.MAX_VALUE : from.distanceToSqr(blockHit.getLocation());
                double fluidDistance = fluidHit == null ? Double.MAX_VALUE : from.distanceToSqr(fluidHit.getLocation());
                return blockDistance <= fluidDistance ? blockHit : fluidHit;
            }, BlockGetterAdvancedSelectionMixin::miss);
        }

        return (BlockHitResult) traverseBlocks(context.getFrom(), context.getTo(), context, (clipContext, pos) -> {
            BlockHitResult result = null;
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos blockPos = pos.offset(x, 0, z);
                    BlockState blockState = getBlockState(blockPos);
                    FluidState fluidState = getFluidState(blockPos);
                    Vec3 from = clipContext.getFrom();
                    Vec3 to = clipContext.getTo();

                    VoxelShape blockShape = clipContext.getBlockShape(blockState, (BlockGetter) this, blockPos);
                    BlockHitResult blockHit = clipWithInteractionOverride(from, to, blockPos, blockShape, blockState);
                    VoxelShape fluidShape = clipContext.getFluidShape(fluidState, (BlockGetter) this, blockPos);
                    BlockHitResult fluidHit = fluidShape.clip(from, to, blockPos);

                    double best = result == null ? Double.MAX_VALUE : from.distanceToSqr(result.getLocation());
                    double blockDistance = blockHit == null ? Double.MAX_VALUE : from.distanceToSqr(blockHit.getLocation());
                    double fluidDistance = fluidHit == null ? Double.MAX_VALUE : from.distanceToSqr(fluidHit.getLocation());
                    result = best <= blockDistance ? (best <= fluidDistance ? result : fluidHit)
                            : (blockDistance <= fluidDistance ? blockHit : fluidHit);
                }
            }
            return result;
        }, clipContext -> miss(clipContext));
    }

    private static BlockHitResult miss(ClipContext context) {
        Vec3 delta = context.getFrom().subtract(context.getTo());
        Vec3 to = context.getTo();
        return BlockHitResult.miss(to, Direction.getNearest(delta.x, delta.y, delta.z), BlockPos.containing(to));
    }
}
