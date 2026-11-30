package com.lycoris.loconautics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lycoris.loconautics.common.advancement.TrainAdvancements;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.world.level.chunk.LevelChunk$BoundTickingBlockEntity", remap = false)
public abstract class BlockEntityTickContextMixin {

    @Shadow
    @Final
    private BlockEntity blockEntity;

    @WrapMethod(method = "tick")
    private void loconautics$withBlockEntityContext(Operation<Void> original) {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide) {
            original.call();
            return;
        }

        TrainAdvancements.enterBlockEntityTick(blockEntity);
        try {
            original.call();
        } finally {
            TrainAdvancements.exitBlockEntityTick(blockEntity);
        }
    }
}
