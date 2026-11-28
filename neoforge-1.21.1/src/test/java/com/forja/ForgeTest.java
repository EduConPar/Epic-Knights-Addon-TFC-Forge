package com.forja;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.forja.forge.ForgeHistory;
import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeQuality;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import com.forja.forge.ForgeWork;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Las cuentas del yunque, que son todo el juego. */
class ForgeTest {

   @Test
   void los_golpes_mueven_lo_que_dicen() {
      assertEquals(-3, ForgeStep.HIT_LIGHT.delta());
      assertEquals(-6, ForgeStep.HIT_MEDIUM.delta());
      assertEquals(-9, ForgeStep.HIT_HARD.delta());
      assertEquals(-15, ForgeStep.DRAW.delta());
      assertEquals(2, ForgeStep.PUNCH.delta());
      assertEquals(7, ForgeStep.BEND.delta());
      assertEquals(13, ForgeStep.UPSET.delta());
      assertEquals(16, ForgeStep.SHRINK.delta());
   }

   @Test
   void el_minimo_de_golpes_es_el_camino_mas_corto() {
      assertEquals(0, ForgeStep.minimumSteps(0));
      assertEquals(1, ForgeStep.minimumSteps(16), "encoger de una");
      assertEquals(1, ForgeStep.minimumSteps(2), "punzar de una");
      assertEquals(2, ForgeStep.minimumSteps(32), "dos veces encoger");
      assertEquals(2, ForgeStep.minimumSteps(29), "encoger y recalcar");
      assertEquals(Integer.MAX_VALUE, ForgeStep.minimumSteps(-1));
      assertEquals(Integer.MAX_VALUE, ForgeStep.minimumSteps(ForgeStep.LIMIT));
   }

   @Test
   void a_todos_los_valores_de_la_barra_se_llega() {
      for (int value = 0; value < ForgeStep.LIMIT; value++) {
         assertTrue(ForgeStep.minimumSteps(value) < Integer.MAX_VALUE, "no se llega a " + value);
      }
   }

   @Test
   void una_regla_de_martillo_la_cumple_cualquier_martillo() {
      ForgeRule hitLast = new ForgeRule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST);
      assertTrue(hitLast.matches(ForgeHistory.EMPTY.push(ForgeStep.HIT_HARD)));
      assertTrue(hitLast.matches(ForgeHistory.EMPTY.push(ForgeStep.HIT_MEDIUM)));
      assertFalse(hitLast.matches(ForgeHistory.EMPTY.push(ForgeStep.DRAW)));
   }

   @Test
   void el_orden_de_las_reglas_se_respeta() {
      ForgeHistory history = ForgeHistory.EMPTY
         .push(ForgeStep.BEND)    // antepenúltimo
         .push(ForgeStep.DRAW)    // penúltimo
         .push(ForgeStep.PUNCH);  // último

      assertTrue(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.LAST).matches(history));
      assertTrue(new ForgeRule(ForgeStep.DRAW, ForgeOrder.SECOND_LAST).matches(history));
      assertTrue(new ForgeRule(ForgeStep.BEND, ForgeOrder.THIRD_LAST).matches(history));
      assertTrue(new ForgeRule(ForgeStep.BEND, ForgeOrder.ANY).matches(history));
      assertTrue(new ForgeRule(ForgeStep.DRAW, ForgeOrder.NOT_LAST).matches(history));
      assertFalse(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.NOT_LAST).matches(history));
      assertFalse(new ForgeRule(ForgeStep.SHRINK, ForgeOrder.ANY).matches(history));
   }

   @Test
   void solo_cuentan_los_tres_ultimos_golpes() {
      ForgeHistory history = ForgeHistory.EMPTY
         .push(ForgeStep.SHRINK)
         .push(ForgeStep.BEND)
         .push(ForgeStep.DRAW)
         .push(ForgeStep.PUNCH);

      assertFalse(new ForgeRule(ForgeStep.SHRINK, ForgeOrder.ANY).matches(history), "ya se salió de la ventana");
   }

   @Test
   void las_reglas_de_posicion_suman_al_minimo() {
      // Llegar a 16 es un golpe: encoger. Si además hay que terminar punzando, ya son dos.
      assertEquals(1, ForgeRule.minimumSteps(16, List.of()));
      assertEquals(2, ForgeRule.minimumSteps(18, List.of(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.LAST))));
   }

   @Test
   void un_martillo_obligatorio_se_puede_dar_mas_fuerte() {
      // 16 encoger, luego un martillo. El fuerte (-9) deja la barra en 7 de una sola vez.
      List<ForgeRule> rules = List.of(new ForgeRule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST));
      assertEquals(2, ForgeRule.minimumSteps(7, rules));
   }

   @Test
   void la_calidad_sale_de_la_eficiencia() {
      assertEquals(ForgeQuality.EXCEPTIONAL, ForgeQuality.byRatio(1.0));
      assertEquals(ForgeQuality.EXCEPTIONAL, ForgeQuality.byRatio(1.49));
      assertEquals(ForgeQuality.GOOD, ForgeQuality.byRatio(1.5));
      assertEquals(ForgeQuality.COMMON, ForgeQuality.byRatio(2.0));
      assertEquals(ForgeQuality.POOR, ForgeQuality.byRatio(5.0));
      assertEquals(ForgeQuality.TERRIBLE, ForgeQuality.byRatio(10.0));
      assertEquals(ForgeQuality.TERRIBLE, ForgeQuality.byRatio(99.0));
   }

   @Test
   void a_mano_nunca_sale_obra_maestra() {
      for (double ratio = 0.5; ratio < 20.0; ratio += 0.25) {
         assertTrue(ForgeQuality.byRatio(ratio) != ForgeQuality.MASTERWORK, "salió obra maestra con " + ratio);
      }
   }

   @Test
   void las_calidades_van_de_peor_a_mejor() {
      ForgeQuality[] all = ForgeQuality.values();
      for (int i = 1; i < all.length; i++) {
         assertTrue(all[i].damage() > all[i - 1].damage(), all[i] + " debería pegar más que " + all[i - 1]);
      }

      assertTrue(ForgeQuality.TERRIBLE.damage() < 1.0, "las malas empeoran el arma");
      assertEquals(1.0, ForgeQuality.COMMON.damage(), 1e-9, "la común es el arma tal cual");
      assertTrue(ForgeQuality.TERRIBLE.extraWear() > 0.0 && ForgeQuality.TERRIBLE.durability() == 0.0);
      assertTrue(ForgeQuality.MASTERWORK.durability() > 0.0 && ForgeQuality.MASTERWORK.extraWear() == 0.0);
   }

   @Test
   void la_barra_no_se_sale_por_los_extremos() {
      assertEquals(0, ForgeWork.START.apply(ForgeStep.DRAW).work(), "por abajo se queda en cero");

      ForgeWork high = ForgeWork.START;
      for (int i = 0; i < 20; i++) {
         high = high.apply(ForgeStep.SHRINK);
      }

      assertEquals(ForgeStep.LIMIT - 1, high.work(), "por arriba se queda en el tope");
      assertEquals(20, high.taken(), "los golpes se cuentan igual");
   }

   @Test
   void una_pieza_termina_con_el_objetivo_y_las_reglas() {
      List<ForgeRule> rules = List.of(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.LAST));
      ForgeWork work = ForgeWork.START.apply(ForgeStep.SHRINK).apply(ForgeStep.PUNCH);

      assertEquals(18, work.work());
      assertTrue(work.isComplete(18, rules, 0));
      assertFalse(work.isComplete(17, rules, 0), "sin holgura hay que clavarlo");
      assertTrue(work.isComplete(17, rules, 1), "con holgura de uno, vale");
      assertFalse(work.isComplete(18, List.of(new ForgeRule(ForgeStep.BEND, ForgeOrder.LAST)), 0));
   }

   @Test
   void forjar_al_minimo_de_golpes_sale_excepcional() {
      List<ForgeRule> rules = List.of(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.LAST));
      ForgeWork work = ForgeWork.START.apply(ForgeStep.SHRINK).apply(ForgeStep.PUNCH);

      assertTrue(work.isComplete(18, rules, 0));
      assertEquals(ForgeQuality.EXCEPTIONAL, work.quality(18, rules));
   }

   @Test
   void dar_vueltas_de_mas_baja_la_calidad() {
      List<ForgeRule> rules = List.of(new ForgeRule(ForgeStep.PUNCH, ForgeOrder.LAST));
      ForgeWork work = ForgeWork.START;
      // Nueve punzadas para llegar a 18, cuando bastaban dos golpes.
      for (int i = 0; i < 9; i++) {
         work = work.apply(ForgeStep.PUNCH);
      }

      assertEquals(18, work.work());
      assertTrue(work.isComplete(18, rules, 0));
      assertEquals(ForgeQuality.COMMON, work.quality(18, rules), "9 golpes de los 2 que hacían falta");
   }

   @Test
   void el_aceite_sube_una_calidad_y_la_mejor_se_queda_igual() {
      assertEquals(ForgeQuality.POOR, ForgeQuality.TERRIBLE.next());
      assertEquals(ForgeQuality.GOOD, ForgeQuality.COMMON.next());
      assertEquals(ForgeQuality.MASTERWORK, ForgeQuality.EXCEPTIONAL.next());
      assertEquals(ForgeQuality.MASTERWORK, ForgeQuality.MASTERWORK.next(),
         "a una obra maestra el aceite ya no le sube nada");
   }
}
