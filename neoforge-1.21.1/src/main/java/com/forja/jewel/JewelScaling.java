package com.forja.jewel;

import com.forja.forge.ForgeQuality;
import com.forja.registry.ForjaComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Lo que multiplica una joya concreta: su metal más la calidad con la que se forjó.
 *
 * <p>Es el único sitio donde se junta todo, y está aparte del mixin para que el mixin no tenga lógica y
 * para poder llamarlo desde cualquier otro sitio que necesite el mismo número —un tooltip, una habilidad—
 * sin repetir la cuenta.
 */
public final class JewelScaling {

   /**
    * El multiplicador de esta joya, o 1 si no es una o si falta el mod.
    *
    * <p>Una joya sin calidad —de creativo, de botín, de antes de este sistema— cuenta como común, que no
    * suma ni resta: rinde lo que diga su metal y nada más.
    */
   public static double of(ItemStack stack) {
      if (stack.isEmpty() || !com.forja.compat.jewel.Jewelry.present()) {
         return 1.0;
      }

      String metal = com.forja.compat.jewel.Jewelry.metalOf(stack).orElse(null);
      if (metal == null) {
         return 1.0;
      }

      ForgeQuality quality = ForgeQuality.of(stack.get(ForjaComponents.QUALITY.get())).orElse(ForgeQuality.COMMON);
      return JewelTier.multiplierOf(metal, quality);
   }

   private JewelScaling() {
   }
}
