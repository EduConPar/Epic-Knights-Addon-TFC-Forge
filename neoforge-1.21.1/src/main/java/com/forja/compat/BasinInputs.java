package com.forja.compat;

import com.forja.plan.ReinforcementTable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Lo que había en una basin de Create justo antes de que se lo comiera la receta.
 *
 * <p>Hace falta porque reforjar una pieza no es fabricar una nueva: la que sale tiene que quedarse con
 * los encantamientos, el desgaste y el nombre de la que entró, y con su calidad —o una mejor, si había
 * aceite—. Y cuando Create avisa de lo que sale, lo que entró ya lo ha sacado del inventario.
 *
 * <p>Así que se apunta al empezar y se borra al terminar. Todo esto pasa en el hilo del servidor y de una
 * basin a la vez, así que con un apunte suelto basta.
 */
public final class BasinInputs {
   private static final List<ItemStack> SNAPSHOT = new ArrayList<>();

   /** Guarda lo que hay en la basin, antes de que la receta se lo lleve. */
   public static void remember(Iterable<ItemStack> contents) {
      SNAPSHOT.clear();
      contents.forEach(stack -> {
         if (!stack.isEmpty()) {
            SNAPSHOT.add(stack.copy());
         }
      });
   }

   public static void forget() {
      SNAPSHOT.clear();
   }

   /**
    * De cuál de las piezas que entraron sale esta: la que la tabla de refuerzos convierte justo en ella.
    */
   public static ItemStack sourceOf(ItemStack result) {
      for (ItemStack stack : SNAPSHOT) {
         if (ReinforcementTable.of(stack.getItem()).filter(item -> item == result.getItem()).isPresent()) {
            return stack;
         }
      }

      return ItemStack.EMPTY;
   }

   private BasinInputs() {
   }
}
