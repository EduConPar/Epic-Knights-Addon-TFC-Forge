package com.forja;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.forja.forge.Chimney;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** La chimenea de la fragua, montada en un mundo de mentira. */
class ChimneyTest {
   /** Un mundo con ladrillos donde se digan y aire en el resto. La fragua está en 0,0,0 y mira al norte (z = -1). */
   private static final class World implements Chimney.Probe {
      private final Set<String> bricks = new HashSet<>();

      World brick(int x, int y, int z) {
         this.bricks.add(x + "," + y + "," + z);
         return this;
      }

      /** Una chimenea de la altura dada, bien hecha: frente libre abajo, cuatro lados encima. */
      World chimney(int height) {
         brick(1, 0, 0).brick(-1, 0, 0).brick(0, 0, 1);
         for (int y = 1; y < height; y++) {
            brick(1, y, 0).brick(-1, y, 0).brick(0, y, 1).brick(0, y, -1);
         }

         return this;
      }

      @Override
      public boolean isBrick(int x, int y, int z) {
         return this.bricks.contains(x + "," + y + "," + z);
      }

      @Override
      public boolean isHollow(int x, int y, int z) {
         return !isBrick(x, y, z);
      }
   }

   private static int height(World world) {
      return Chimney.height(world, 0, -1);
   }

   @Test
   void sin_ladrillos_no_hay_chimenea() {
      assertEquals(0, height(new World()));
      assertEquals(1, Chimney.level(0), "una fragua sola calienta al nivel 1");
   }

   @Test
   void la_fila_de_la_fragua_deja_libre_el_frente() {
      assertEquals(1, height(new World().chimney(1)));
      assertEquals(0, height(new World().brick(1, 0, 0).brick(-1, 0, 0)), "sin el de detrás no cuenta");
   }

   @Test
   void tres_de_alto_calienta_al_rojo_y_seis_al_maximo() {
      assertEquals(3, height(new World().chimney(3)));
      assertEquals(2, Chimney.level(3));
      assertEquals(5, height(new World().chimney(5)));
      assertEquals(2, Chimney.level(5));
      assertEquals(6, height(new World().chimney(6)));
      assertEquals(3, Chimney.level(6));
   }

   @Test
   void mas_alta_no_calienta_mas() {
      assertEquals(Chimney.LIMIT, height(new World().chimney(10)));
      assertEquals(3, Chimney.level(height(new World().chimney(10))));
   }

   @Test
   void un_hueco_en_la_pared_corta_la_altura() {
      World world = new World().chimney(6);
      world.bricks.remove("0,3,1");
      assertEquals(3, height(world), "cuenta hasta la fila que falla");
   }

   @Test
   void la_columna_tiene_que_estar_hueca() {
      World world = new World().chimney(6).brick(0, 2, 0);
      assertEquals(2, height(world), "un bloque dentro tapa la chimenea");
   }

   @Test
   void el_frente_depende_de_hacia_donde_mire() {
      // Mirando al este (x = +1), el hueco de la fila de abajo tiene que estar al este.
      World world = new World().brick(-1, 0, 0).brick(0, 0, 1).brick(0, 0, -1);
      assertEquals(1, Chimney.height(world, 1, 0));
      assertEquals(0, Chimney.height(world, 0, -1), "con el frente al norte le falta el ladrillo del este");
   }
}
