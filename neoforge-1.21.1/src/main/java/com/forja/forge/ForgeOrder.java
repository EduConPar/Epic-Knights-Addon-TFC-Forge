package com.forja.forge;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** Dónde tiene que caer un golpe para cumplir una regla. */
public enum ForgeOrder {
   /** En cualquiera de los tres últimos. */
   ANY,
   /** En el último. */
   LAST,
   /** En los tres últimos, pero no en el último. */
   NOT_LAST,
   /** Justo en el penúltimo. */
   SECOND_LAST,
   /** Justo en el antepenúltimo. */
   THIRD_LAST;

   public String key() {
      return name().toLowerCase(Locale.ROOT);
   }

   public static Optional<ForgeOrder> of(String key) {
      if (key == null) {
         return Optional.empty();
      }

      String wanted = key.toLowerCase(Locale.ROOT);
      return Stream.of(values()).filter(order -> order.key().equals(wanted)).findFirst();
   }
}
