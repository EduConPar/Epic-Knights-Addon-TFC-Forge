package com.forja.registry;

import com.forja.Forja;
import com.forja.recipe.AssemblyRecipe;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;

/** El tipo de receta del montaje de armas. */
public final class ForjaRecipes {
   public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
      DeferredRegister.create(Registries.RECIPE_SERIALIZER, Forja.MOD_ID);

   public static final Supplier<RecipeSerializer<AssemblyRecipe>> ASSEMBLY = SERIALIZERS.register(
      "montaje", () -> new SimpleCraftingRecipeSerializer<>(AssemblyRecipe::new)
   );

   public static final Supplier<RecipeSerializer<com.forja.recipe.PlanRecipe>> PLAN = SERIALIZERS.register(
      "plano", () -> new SimpleCraftingRecipeSerializer<>(com.forja.recipe.PlanRecipe::new)
   );

   private ForjaRecipes() {
   }
}
