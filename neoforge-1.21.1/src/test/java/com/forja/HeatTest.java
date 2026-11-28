package com.forja;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.forja.compat.HeatSources;
import org.junit.jupiter.api.Test;

/** El calor que da el quemador de Create, leído de su blockstate. */
class HeatTest {

   @Test
   void los_niveles_de_create_valen_lo_que_deben() {
      assertEquals(HeatSources.HIGH, HeatSources.levelOf("kindled"));
      assertEquals(HeatSources.MAX, HeatSources.levelOf("seething"), "superheated es el máximo");
      assertEquals(HeatSources.LOW, HeatSources.levelOf("smouldering"));
      assertEquals(HeatSources.LOW, HeatSources.levelOf("fading"));
      assertEquals(HeatSources.NONE, HeatSources.levelOf("none"));
   }

   @Test
   void un_nivel_desconocido_no_calienta() {
      assertEquals(HeatSources.NONE, HeatSources.levelOf(null));
      assertEquals(HeatSources.NONE, HeatSources.levelOf(""));
      assertEquals(HeatSources.NONE, HeatSources.levelOf("lo_que_sea"));
   }

   @Test
   void da_igual_como_venga_escrito() {
      assertEquals(HeatSources.HIGH, HeatSources.levelOf("KINDLED"));
      assertEquals(HeatSources.LOW, HeatSources.levelOf("Smouldering"));
   }
}
