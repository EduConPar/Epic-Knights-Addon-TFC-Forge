package com.forja.plan;

import com.forja.item.DoubleIngotItem;
import com.forja.metal.ForgeMetal;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

/**
 * Una pieza de metal que se puede calentar y trabajar: un lingote o un lingote doble.
 *
 * @param metal   de qué es
 * @param ingots  cuánto metal lleva: 1 un lingote, 2 uno doble
 */
public record Piece(ForgeMetal metal, int ingots) {

   /** La pieza que es esta pila, si es alguna. */
   public static Optional<Piece> of(ItemStack stack) {
      if (stack.isEmpty()) {
         return Optional.empty();
      }

      if (stack.getItem() instanceof DoubleIngotItem doubled) {
         return Optional.of(new Piece(doubled.metal(), 2));
      }

      return ForgeMetal.ofIngot(stack).map(metal -> new Piece(metal, 1));
   }
}
