package de.mrjulsen.paw.registry;

import com.lycoris.loconautics.LoconauticsConstants;
import de.mrjulsen.paw.PantographsAndWires;
import de.mrjulsen.paw.data.recipes.CombineWireRecipe;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public final class ModRecipes {
    private ModRecipes() {}

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(LoconauticsConstants.MOD_ID, Registries.RECIPE_SERIALIZER);

    public static final RegistrySupplier<RecipeSerializer<CombineWireRecipe>> COMBINE_WIRE = SERIALIZERS.register(ResourceLocation.fromNamespaceAndPath(PantographsAndWires.MOD_ID, "combine_wire"), () -> new SimpleCraftingRecipeSerializer<>(CombineWireRecipe::new));

    public static void init() {
        SERIALIZERS.register();
    }
}
