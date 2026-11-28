package com.forja.jewel;

import java.util.Locale;
import java.util.Optional;

/**
 * Un patrón de joyería tal y como lo ve la forja: cuántas gemas lleva, hasta qué metal admite y si es
 * colgante o anillo.
 *
 * <p>Todo esto sale de los datos de Iron's Jewelry, pero traducido a algo que no sabe de Minecraft, para
 * que las cuentas del yunque se puedan probar sin el juego.
 *
 * @param pattern id del patrón, {@code irons_jewelry:gemset_ring}
 * @param pendant si va al cuello; si no, al dedo
 * @param sockets cuántas gemas hay que engarzar
 * @param cap     el mejor metal que admite el aro
 */
public record JewelSpec(String pattern, boolean pendant, int sockets, JewelTier cap) {

   /** Si este metal cabe en la pieza: el tope del patrón manda, y por debajo vale todo. */
   public boolean allows(JewelTier metal) {
      return metal.ordinal() <= this.cap.ordinal();
   }

   public boolean allows(String metal) {
      return JewelTier.of(metal).filter(this::allows).isPresent();
   }

   /** La forma que toca para el engarce número {@code filled}. */
   public JewelForm form(int filled) {
      return JewelForm.of(filled, this.pendant);
   }

   /**
    * El escalón que nombra una etiqueta de las nuestras: {@code forja:metal_hasta_fino} es
    * {@link JewelTier#FINE}. Es la misma etiqueta que escribe {@code tools/joyeria.py}, así que el tope de
    * cada pieza se dice en un sitio y solo en uno.
    */
   public static Optional<JewelTier> capOf(String tag) {
      String marker = "metal_hasta_";
      int at = tag == null ? -1 : tag.indexOf(marker);
      if (at < 0) {
         return Optional.empty();
      }

      return switch (tag.substring(at + marker.length()).toLowerCase(Locale.ROOT)) {
         case "pobre" -> Optional.of(JewelTier.POOR);
         case "comun" -> Optional.of(JewelTier.COMMON);
         case "bueno" -> Optional.of(JewelTier.GOOD);
         case "fino" -> Optional.of(JewelTier.FINE);
         case "supremo" -> Optional.of(JewelTier.SUPREME);
         default -> Optional.empty();
      };
   }
}
