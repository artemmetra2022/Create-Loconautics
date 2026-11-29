package com.lycoris.loconautics.content.blueprint;

import com.lycoris.loconautics.LoconauticsConstants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Method;
import java.util.Set;

/**
 * Sets the copied block of a copycat. Done by reflection so Copycats+ stays an optional runtime dependency:
 * simple copycats have setMaterial(BlockState); Copycats+ multi-state ones keep a material per property.
 */
final class BlueprintMaterials {

    private BlueprintMaterials() {}

    static boolean apply(BlockEntity be, BlockState material) {
        ItemStack item = new ItemStack(material.getBlock().asItem());
        try {
            Method storageGetter = find(be, "getMaterialItemStorage");
            if (storageGetter != null) {
                Object storage = storageGetter.invoke(be);
                Method props = storage.getClass().getMethod("getAllProperties");
                Method setMat = find(be, "setMaterial", String.class, BlockState.class);
                Method setItem = find(be, "setConsumedItem", String.class, ItemStack.class);
                for (Object p : (Set<?>) props.invoke(storage)) {
                    if (setMat != null) setMat.invoke(be, p, material);
                    if (setItem != null) setItem.invoke(be, p, item);
                }
                return setMat != null;
            }
            Method setMat = find(be, "setMaterial", BlockState.class);
            if (setMat == null) return false;
            setMat.invoke(be, material);
            Method setItem = find(be, "setConsumedItem", ItemStack.class);
            if (setItem != null) setItem.invoke(be, item);
            return true;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            LoconauticsConstants.LOGGER.warn("[Blueprint] couldn't set copycat material on {}", be.getType(), ex);
            return false;
        }
    }

    private static Method find(Object o, String name, Class<?>... params) {
        try {
            return o.getClass().getMethod(name, params);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
