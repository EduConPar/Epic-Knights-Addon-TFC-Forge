package com.forja.recipe;

import com.forja.item.HeadItem;
import com.forja.item.PlanItem;
import com.forja.registry.ForjaItems;
import com.forja.registry.ForjaRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Copiar una cabeza en un plano: papel y una cabeza forjada, y la cabeza se devuelve.
 *
 * <p>Que haya que traer una cabeza hecha a mano no es capricho: obliga a forjar uno mismo lo que se
 * quiera automatizar después.
 */
public class PlanRecipe extends CustomRecipe {
   public PlanRecipe(CraftingBookCategory category) {
      super(category);
   }

   @Override
   public boolean matches(CraftingInput input, Level level) {
      return find(input) != null;
   }

   @Override
   public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
      ItemStack head = find(input);
      return head == null
         ? ItemStack.EMPTY
         : PlanItem.of(ForjaItems.PLAN.get(), ((HeadItem)head.getItem()).type());
   }

   /** La cabeza vuelve al jugador; lo que se gasta es el papel. */
   @Override
   public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
      NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
      for (int i = 0; i < input.size(); i++) {
         if (input.getItem(i).getItem() instanceof HeadItem) {
            left.set(i, input.getItem(i).copy());
         }
      }

      return left;
   }

   /** La cabeza de la mesa, si lo que hay es exactamente una cabeza y un papel. */
   private static ItemStack find(CraftingInput input) {
      ItemStack head = null;
      int paper = 0;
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
         } else if (stack.is(Items.PAPER)) {
            paper++;
         } else {
            return null;
         }
      }

      return head != null && paper == 1 ? head : null;
   }

   @Override
   public boolean canCraftInDimensions(int width, int height) {
      return width * height >= 2;
   }

   @Override
   public RecipeSerializer<?> getSerializer() {
      return ForjaRecipes.PLAN.get();
   }
}
