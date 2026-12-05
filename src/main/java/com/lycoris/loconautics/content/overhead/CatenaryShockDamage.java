package com.lycoris.loconautics.content.overhead;

import com.lycoris.loconautics.LoconauticsConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** The live overhead contact wire. Masts and poles are not part of this damage type. */
public final class CatenaryShockDamage extends DamageSource {

    private static final ResourceKey<DamageType> TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, LoconauticsConstants.id("catenary_shock"));
    private static final String KEY = "death.attack.loconautics.catenary_shock";

    private CatenaryShockDamage(Holder<DamageType> type) {
        super(type, null, null);
    }

    public static DamageSource of(ServerLevel level) {
        return new CatenaryShockDamage(level.damageSources().source(TYPE).typeHolder());
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity victim) {
        return Component.translatable(KEY, victim.getDisplayName());
    }
}
