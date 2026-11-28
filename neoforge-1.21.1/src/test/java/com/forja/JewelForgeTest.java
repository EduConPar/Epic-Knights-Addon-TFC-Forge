package com.forja;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.forja.forge.ForgeQuality;
import com.forja.forge.ForgeStep;
import com.forja.jewel.JewelForm;
import com.forja.jewel.JewelProgress;
import com.forja.jewel.JewelSpec;
import com.forja.jewel.JewelTier;
import org.junit.jupiter.api.Test;

/** Forjar una joya: las gemas de una en una, y la calidad final es la media de todas. */
class JewelForgeTest {

   private static JewelProgress anillo() {
      return JewelProgress.start("irons_jewelry:superior_gemset_ring", "netherite");
   }

   @Test
   void las_gemas_entran_de_una_en_una() {
      JewelProgress work = anillo();
      assertEquals(0, work.filled());
      assertFalse(work.complete(2));

      work = work.with("irons_jewelry:ruby", ForgeQuality.GOOD);
      assertEquals(1, work.filled());
      assertFalse(work.complete(2), "con un anillo de dos engarces, una gema no termina la pieza");

      work = work.with("irons_jewelry:sapphire", ForgeQuality.GOOD);
      assertTrue(work.complete(2));
      assertEquals(2, work.gems().size());
   }

   @Test
   void la_calidad_es_la_media_de_las_gemas() {
      // Dos iguales dan la misma.
      assertEquals(ForgeQuality.GOOD, anillo()
         .with("a", ForgeQuality.GOOD)
         .with("b", ForgeQuality.GOOD)
         .quality());

      // Una excepcional y una mala se quedan en el medio, no en la mejor.
      ForgeQuality mezcla = anillo()
         .with("a", ForgeQuality.EXCEPTIONAL)
         .with("b", ForgeQuality.POOR)
         .quality();
      assertNotEquals(ForgeQuality.EXCEPTIONAL, mezcla, "un engarce malo tiene que notarse");
      assertEquals(ForgeQuality.COMMON, mezcla, "1,15 y 0,80 dan 0,975, que es común");
   }

   @Test
   void un_engarce_estropeado_baja_la_pieza_pero_no_la_arruina() {
      JewelProgress bueno = anillo().with("a", ForgeQuality.EXCEPTIONAL).with("b", ForgeQuality.EXCEPTIONAL);
      JewelProgress tocado = anillo().with("a", ForgeQuality.EXCEPTIONAL).with("b", ForgeQuality.TERRIBLE);
      assertTrue(tocado.multiplier() < bueno.multiplier());
      assertTrue(tocado.multiplier() > JewelTier.multiplierOf("netherite", ForgeQuality.TERRIBLE),
         "la gema buena tira de la media hacia arriba");
   }

   @Test
   void a_martillo_no_sale_obra_maestra() {
      // Ninguna calidad de yunque es obra maestra, así que ninguna media puede serlo: la joyería de obra
      // maestra es de la línea de Create y del botín, no de artesanía.
      for (int golpes = 1; golpes < 40; golpes++) {
         assertNotEquals(ForgeQuality.MASTERWORK, ForgeQuality.of(golpes, 10));
      }

      JewelProgress perfecta = anillo()
         .with("a", ForgeQuality.EXCEPTIONAL)
         .with("b", ForgeQuality.EXCEPTIONAL)
         .with("c", ForgeQuality.EXCEPTIONAL);
      assertEquals(ForgeQuality.EXCEPTIONAL, perfecta.quality(), "el techo forjando a mano");
   }

   @Test
   void sin_gemas_la_pieza_vale_lo_que_su_metal() {
      assertEquals(ForgeQuality.COMMON, anillo().quality());
      assertEquals(1.50, anillo().multiplier(), 1e-9);
   }

   @Test
   void el_patron_manda_hasta_que_metal_admite() {
      JewelSpec sencillo = new JewelSpec("irons_jewelry:gemset_ring", false, 1, JewelTier.GOOD);
      assertTrue(sencillo.allows("gold"));
      assertTrue(sencillo.allows("copper"), "por debajo del tope vale todo");
      assertFalse(sencillo.allows("netherite"), "el anillo de engarce no llega a netherita");
      assertFalse(sencillo.allows("emerald"), "una gema no es metal de aro");
   }

   @Test
   void los_topes_salen_de_las_etiquetas_que_genera_el_script() {
      assertEquals(JewelTier.FINE, JewelSpec.capOf("forja:metal_hasta_fino").orElseThrow());
      assertEquals(JewelTier.SUPREME, JewelSpec.capOf("#forja:metal_hasta_supremo").orElseThrow());
      assertTrue(JewelSpec.capOf("forja:otra_cosa").isEmpty());
   }

   @Test
   void la_primera_gema_da_forma_y_las_siguientes_solo_remachan() {
      JewelSpec anillo = new JewelSpec("irons_jewelry:superior_gemset_ring", false, 2, JewelTier.SUPREME);
      assertEquals(JewelForm.RING, anillo.form(0));
      assertEquals(JewelForm.SETTING, anillo.form(1));
      assertTrue(anillo.form(1).rules().size() < anillo.form(0).rules().size(),
         "sobre una pieza hecha se trabaja menos");

      JewelSpec colgante = new JewelSpec("irons_jewelry:rhinestone_amulet", true, 3, JewelTier.SUPREME);
      assertEquals(JewelForm.PENDANT, colgante.form(0));
      assertEquals(JewelForm.SETTING, colgante.form(2));
   }

   @Test
   void las_reglas_del_engarce_se_pueden_cumplir() {
      // Que una forma sea imposible es el fallo que más caro sale: el jugador machaca y nunca termina.
      for (JewelForm form : JewelForm.values()) {
         for (int target = 40; target < 114; target++) {
            int minimum = com.forja.forge.ForgeRule.minimumSteps(target, form.rules());
            assertNotEquals(Integer.MAX_VALUE, minimum, form + " con objetivo " + target + " no tiene salida");
            assertTrue(minimum <= ForgeStep.LIMIT, form + " pide demasiados golpes");
         }
      }
   }

   @Test
   void el_lingote_de_diamante_entra_por_sus_dos_nombres() {
      // La forja lo llama «diamond» y su material de joyería es «forja:diamond_ingot». Si uno de los dos se
      // queda fuera, el escalón fino se cae a común sin avisar.
      assertEquals(JewelTier.FINE, JewelTier.of("diamond").orElseThrow());
      assertEquals(JewelTier.FINE, JewelTier.of("diamond_ingot").orElseThrow());
      assertEquals("forja:diamond_ingot", JewelTier.materialOf("diamond").orElseThrow());
      assertEquals("irons_jewelry:netherite", JewelTier.materialOf("netherite").orElseThrow());
      assertTrue(JewelTier.materialOf("emerald").isEmpty());
   }
}
