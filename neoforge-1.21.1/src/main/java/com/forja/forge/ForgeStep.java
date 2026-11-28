package com.forja.forge;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Locale;
import java.util.Optional;

/**
 * Los ocho golpes que se le pueden dar a una pieza en el yunque.
 *
 * <p>Cada uno mueve el trabajo de la pieza por una cantidad fija: los golpes y el estirado lo bajan,
 * el resto lo sube. Forjar es llegar exactamente al número que pide la receta, así que las cuentas
 * son todo lo que hay: el resto —el calor, el martillo, la mena— solo decide si puedes dar el golpe.
 */
public enum ForgeStep {
   /** Golpe ligero. */
   HIT_LIGHT(-3),
   /** Golpe medio: dos ligeros. */
   HIT_MEDIUM(-6),
   /** Golpe fuerte: tres ligeros. */
   HIT_HARD(-9),
   /** Estirar. El que más baja. */
   DRAW(-15),
   /** Punzar. */
   PUNCH(2),
   /** Doblar. */
   BEND(7),
   /** Recalcar. */
   UPSET(13),
   /** Encoger. El que más sube. */
   SHRINK(16);

   /** El trabajo de una pieza va de 0 a {@code LIMIT - 1}. */
   public static final int LIMIT = 150;

   public static final ForgeStep[] VALUES = values();

   /**
    * Cuántos golpes hacen falta, como mínimo, para llegar a cada valor desde cero.
    *
    * <p>Se calcula una vez recorriendo en anchura todos los valores alcanzables: el primero que toca
    * un número es, por definición, el camino más corto hasta él. Hace falta para medir la calidad,
    * que no es más que comparar los golpes que has dado con los que hacían falta.
    */
   private static final int[] MINIMUM = minimumTable();

   private final int delta;

   ForgeStep(int delta) {
      this.delta = delta;
   }

   /** Lo que mueve este golpe el trabajo de la pieza. */
   public int delta() {
      return this.delta;
   }

   /** Si es uno de los tres golpes de martillo, que para las reglas cuentan como el mismo. */
   public boolean isHit() {
      return this == HIT_LIGHT || this == HIT_MEDIUM || this == HIT_HARD;
   }

   /** El nombre con el que va y viene en JSON y por la red. */
   public String key() {
      return name().toLowerCase(Locale.ROOT);
   }

   /** El golpe de una clave, o vacío si no es ninguno. */
   public static Optional<ForgeStep> of(String key) {
      if (key == null) {
         return Optional.empty();
      }

      String wanted = key.toLowerCase(Locale.ROOT);
      return Arrays.stream(VALUES).filter(step -> step.key().equals(wanted)).findFirst();
   }

   /**
    * Golpes mínimos para llegar a {@code target} desde cero, o {@link Integer#MAX_VALUE} si está
    * fuera de la barra.
    */
   public static int minimumSteps(int target) {
      return target < 0 || target >= LIMIT ? Integer.MAX_VALUE : MINIMUM[target];
   }

   private static int[] minimumTable() {
      int[] steps = new int[LIMIT];
      Arrays.fill(steps, -1);
      steps[0] = 0;

      Deque<Integer> pending = new ArrayDeque<>();
      pending.add(0);
      while (!pending.isEmpty()) {
         int value = pending.removeFirst();
         for (ForgeStep step : VALUES) {
            int next = value + step.delta;
            if (next >= 0 && next < LIMIT && steps[next] == -1) {
               steps[next] = steps[value] + 1;
               pending.addLast(next);
            }
         }
      }

      // Un valor al que no se llega nunca cuesta infinito, no -1: así las comparaciones no mienten.
      for (int i = 0; i < steps.length; i++) {
         if (steps[i] == -1) {
            steps[i] = Integer.MAX_VALUE;
         }
      }

      return steps;
   }
}
