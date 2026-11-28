package com.forja;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.forja.forge.ForgeQuality;
import com.forja.jewel.JewelTier;
import org.junit.jupiter.api.Test;

/** La escalera de la joyería: el metal manda y la forja suma. */
class JewelTest {

   @Test
   void el_metal_pone_la_base() {
      assertEquals(0.50, JewelTier.of("copper").orElseThrow().multiplier());
      assertEquals(1.25, JewelTier.of("diamond").orElseThrow().multiplier());
      assertEquals(1.50, JewelTier.of("netherite").orElseThrow().multiplier());
      assertTrue(JewelTier.of("emerald").isEmpty(), "una gema no es un metal de joyería");
   }

   @Test
   void la_forja_se_suma_y_no_multiplica() {
      // Netherita obra maestra: 1,50 + 0,25. El techo del sistema.
      assertEquals(1.75, JewelTier.multiplierOf("netherite", ForgeQuality.MASTERWORK), 1e-9);
      // Cobre muy mal forjado: 0,50 - 0,25. El suelo.
      assertEquals(0.25, JewelTier.multiplierOf("copper", ForgeQuality.TERRIBLE), 1e-9);
      // Sin forjar cuenta como común, que no suma ni resta.
      assertEquals(1.00, JewelTier.multiplierOf("gold", ForgeQuality.COMMON), 1e-9);
   }

   @Test
   void el_techo_de_una_estadistica_son_tres_piezas() {
      // Dos anillos y un colgante, una estadística por pieza, todo al máximo.
      double techo = 3 * JewelTier.multiplierOf("netherite", ForgeQuality.MASTERWORK);
      assertEquals(5.25, techo, 1e-9, "con la vida a base 1, menos de tres corazones");
   }
}
