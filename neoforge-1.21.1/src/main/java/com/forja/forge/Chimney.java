package com.forja.forge;

/**
 * La chimenea de la fragua: cuánto mide, y cuánto calor da.
 *
 * <p>Una fragua sola, con lava debajo, calienta poco. Para más calor se le levanta una chimenea de
 * ladrillos: una columna hueca justo encima, rodeada de ladrillos por los cuatro lados, que baja hasta la
 * fragua. A la altura de la propia fragua los ladrillos van a los lados y detrás; el frente se deja
 * libre, que es por donde se usa. La altura se cuenta desde esa fila: la de la fragua es la primera.
 *
 * <p>Sin Minecraft dentro: el mundo se pregunta a través de {@link Probe}, con posiciones relativas a la
 * fragua, así que se puede probar con un mundo de mentira.
 */
public final class Chimney {
   /** Con esta altura la fragua calienta al rojo. */
   public static final int HIGH_HEIGHT = 3;
   /** Y con esta, al máximo: lo único que pone al rojo la netherita. */
   public static final int MAX_HEIGHT = 6;
   /** No se mira más arriba: una chimenea más alta no calienta más. */
   public static final int LIMIT = MAX_HEIGHT;

   /** Lo que hay en cada posición, relativa a la fragua. {@code y = 0} es la fila de la fragua. */
   public interface Probe {
      boolean isBrick(int x, int y, int z);

      boolean isHollow(int x, int y, int z);
   }

   /**
    * Cuántas filas de chimenea completas tiene, contando la de la fragua; 0 si ni esa está completa.
    *
    * @param frontX hacia dónde mira el frente de la fragua, en x
    * @param frontZ y en z
    */
   public static int height(Probe probe, int frontX, int frontZ) {
      int[][] sides = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

      for (int[] side : sides) {
         boolean front = side[0] == frontX && side[1] == frontZ;
         if (!front && !probe.isBrick(side[0], 0, side[1])) {
            return 0;
         }
      }

      int height = 1;
      while (height < LIMIT) {
         int y = height;
         if (!probe.isHollow(0, y, 0)) {
            break;
         }

         boolean closed = true;
         for (int[] side : sides) {
            if (!probe.isBrick(side[0], y, side[1])) {
               closed = false;
               break;
            }
         }

         if (!closed) {
            break;
         }

         height++;
      }

      return height;
   }

   /** El nivel de calor de una chimenea de esta altura: 1 sin chimenea, 2 al rojo, 3 al máximo. */
   public static int level(int height) {
      return height >= MAX_HEIGHT ? 3 : height >= HIGH_HEIGHT ? 2 : 1;
   }

   private Chimney() {
   }
}
