package com.forja.recipe;

import com.forja.item.HeadItem;
import com.forja.plan.ForgePlans;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * El montaje en la mesa: una cabeza y sus empuñaduras dan el arma, con la calidad de la cabeza.
 *
 * <p>Una receta especial y no una por arma: qué arma sale depende del metal de la cabeza, que va en un
 * componente, y eso una receta normal no lo sabe leer. Las de asta llevan dos empuñaduras; el resto, una.
 * La forma da igual: basta con que en la mesa estén la cabeza, sus empuñaduras y nada más.
 */
public class AssemblyRecipe extends CustomRecipe {
   /** Las empuñaduras que valen. Por defecto, las de Epic Knights (palo con tira de cuero). */
   public static final TagKey<Item> HILTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forja", "hilts"));

   public AssemblyRecipe(CraftingBookCategory category) {
      super(category);
   }

   @Override
   public boolean matches(CraftingInput input, Level level) {
      return find(input) != null;
   }

   @Override
   public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
      ItemStack head = find(input);
      if (head == null) {
         return ItemStack.EMPTY;
      }

      return ForgePlans.weaponOf(head).map(weapon -> {
         ItemStack result = new ItemStack(weapon);
         String quality = head.get(ForjaComponents.QUALITY.get());
         if (quality != null) {
            result.set(ForjaComponents.QUALITY.get(), quality);
         }

         return result;
      }).orElse(ItemStack.EMPTY);
   }

   /** La cabeza de la mesa si lo que hay es exactamente una cabeza con sus empuñaduras. */
   private static ItemStack find(CraftingInput input) {
      ItemStack head = null;
      int hilts = 0;
      for (int i = 0; i < input.size(); i++) {
         ItemStack stack = input.getItem(i);
         if (stack.isEmpty()) {
            continue;
         }

         if (stack.getItem() instanceof HeadItem) {
            if (head != null) {
               return null;
            }

            head = stack;
         } else if (stack.is(HILTS)) {
            hilts++;
         } else {
            return null;
         }
      }

      if (head == null || ForgePlans.weaponOf(head).isEmpty()) {
         return null;
      }

      return ((HeadItem)head.getItem()).type().hilts() == hilts ? head : null;
   }

   @Override
   public boolean canCraftInDimensions(int width, int height) {
      return width * height >= 2;
   }

   @Override
   public RecipeSerializer<?> getSerializer() {
      return ForjaRecipes.ASSEMBLY.get();
   }
}
