package dev.travelboy.firmasalting.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmasalting.FirmaSalting;
import dev.travelboy.firmasalting.recipe.SaltCuringRecipe;

/** The {@code firmasalting:salt_curing} recipe type and its serializer. */
public final class FSRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, FirmaSalting.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, FirmaSalting.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SaltCuringRecipe>> SALT_CURING =
        TYPES.register("salt_curing", () -> RecipeType.simple(FirmaSalting.id("salt_curing")));
    public static final DeferredHolder<RecipeSerializer<?>, SaltCuringRecipe.Serializer> SALT_CURING_SERIALIZER =
        SERIALIZERS.register("salt_curing", SaltCuringRecipe.Serializer::new);

    private FSRecipes() {}
}
