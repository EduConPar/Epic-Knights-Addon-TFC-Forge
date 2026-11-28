package com.forja.forge;

import java.util.Optional;

/**
 * Los tres últimos golpes de una pieza, del más reciente al más antiguo.
 *
 * <p>No hace falta guardar más: las reglas solo hablan del último, el penúltimo y el antepenúltimo.
 * {@code null} es «todavía no se ha dado ese golpe».
 */
public record ForgeHistory(ForgeStep last, ForgeStep secondLast, ForgeStep thirdLast) {
   public static final ForgeHistory EMPTY = new ForgeHistory(null, null, null);

   /** La historia que queda después de dar {@code step}: todo corre un puesto. */
   public ForgeHistory push(ForgeStep step) {
      return new ForgeHistory(step, this.last, this.secondLast);
   }

   /** El golpe de una posición, o vacío si aún no se ha dado. */
   public Optional<ForgeStep> at(ForgeOrder order) {
      return Optional.ofNullable(switch (order) {
         case LAST -> this.last;
         case SECOND_LAST -> this.secondLast;
         case THIRD_LAST -> this.thirdLast;
         default -> null;
      });
   }

   /** Si no se ha dado ningún golpe todavía. */
   public boolean isEmpty() {
      return this.last == null && this.secondLast == null && this.thirdLast == null;
   }
}
