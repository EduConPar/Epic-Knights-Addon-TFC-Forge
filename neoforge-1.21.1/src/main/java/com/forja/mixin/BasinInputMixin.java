package com.forja.mixin;

import com.forja.compat.BasinInputs;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apunta lo que hay en la basin antes de que la receta se lo coma.
 *
 * <p>Create saca lo que entra del inventario antes de avisar de lo que sale, así que para que una pieza
 * reforjada conserve lo que traía hay que mirarla aquí, que es el único momento en que sigue ahí.
 */
@Mixin(targets = "com.simibubi.create.content.processing.basin.BasinRecipe", remap = false)
public class BasinInputMixin {

   @Inject(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;)Z",
      at = @At("HEAD"), remap = false, require = 0)
   private static void forja$apunta(BasinBlockEntity basin, Recipe<?> recipe, CallbackInfoReturnable<Boolean> info) {
      var inventory = basin.getInputInventory();
      List<ItemStack> contents = new ArrayList<>();
      for (int slot = 0; slot < inventory.getSlots(); slot++) {
         contents.add(inventory.getStackInSlot(slot));
      }

      BasinInputs.remember(contents);
   }

   @Inject(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;)Z",
      at = @At("RETURN"), remap = false, require = 0)
   private static void forja$olvida(BasinBlockEntity basin, Recipe<?> recipe, CallbackInfoReturnable<Boolean> info) {
      BasinInputs.forget();
   }
}
