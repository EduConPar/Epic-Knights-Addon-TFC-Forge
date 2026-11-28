package com.forja.forge;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lo bien que ha quedado una pieza, de peor a mejor.
 *
 * <p>A mano se mide por eficiencia, como en TerraFirmaCraft: golpes dados entre golpes que hacían
 * falta. Forjando limpio se llega hasta {@link #EXCEPTIONAL}; {@link #MASTERWORK} no sale del yunque,
 * solo de la línea de Create, y es lo único que un humano no puede igualar.
 *
 * <p>Las dos primeras empeoran el arma: una pieza a la que se le han dado sesenta golpes para lo que
 * pedía seis no es una pieza normal, es una pieza estropeada.
 *
 * <p>Los bonos son pequeños a propósito: el daño se suma después a los encantamientos y a los árboles
 * de warMod, y una obra maestra no debería romper el balance, solo notarse.
 */
public enum ForgeQuality {
   /** Muy mala: se le han dado más de diez veces los golpes necesarios. */
   TERRIBLE(Double.POSITIVE_INFINITY, 0.75, 0.25, 0.75),
   /** Mala. */
   POOR(10.0, 0.80, 0.15, 0.80),
   /** Común: lo que sale de forjar sin prisa pero sin tino. */
   COMMON(5.0, 1.00, 0.00, 1.00),
   /** Buena. */
   GOOD(2.0, 1.10, -0.10, 1.10),
   /** Excepcional: el techo de un herrero de carne y hueso. */
   EXCEPTIONAL(1.5, 1.15, -0.15, 1.15),
   /** Obra maestra: solo la da Create. */
   MASTERWORK(0.0, 1.25, -0.25, 1.25);

   private final double maxRatio;
   private final double damage;
   private final double wear;
   private final double efficiency;

   /**
    * @param maxRatio   tope de golpes dados entre necesarios para merecerla a mano
    * @param damage     daño del arma sobre el suyo normal
    * @param wear       desgaste: positivo, probabilidad de que cada punto cuente doble; negativo,
    *                   probabilidad de ahorrárselo
    * @param efficiency velocidad de minado sobre la normal
    */
   ForgeQuality(double maxRatio, double damage, double wear, double efficiency) {
      this.maxRatio = maxRatio;
      this.damage = damage;
      this.wear = wear;
      this.efficiency = efficiency;
   }

   /**
    * El escalón de encima, o ella misma si ya es obra maestra.
    *
    * <p>Lo usa el reforjado con aceite: sube una calidad, y a la mejor ya no hay nada que subirle.
    */
   public ForgeQuality next() {
      ForgeQuality[] all = values();
      return this.ordinal() + 1 < all.length ? all[this.ordinal() + 1] : this;
   }

   public double maxRatio() {
      return this.maxRatio;
   }

   public double damage() {
      return this.damage;
   }

   /** Probabilidad de ahorrarse cada punto de desgaste. 0 si la calidad no llega a ahorrar. */
   public double durability() {
      return Math.max(0.0, -this.wear);
   }

   /** Probabilidad de que cada punto de desgaste cuente doble. 0 salvo en las malas. */
   public double extraWear() {
      return Math.max(0.0, this.wear);
   }

   public double efficiency() {
      return this.efficiency;
   }

   public String key() {
      return name().toLowerCase(Locale.ROOT);
   }

   public static Optional<ForgeQuality> of(String key) {
      if (key == null) {
         return Optional.empty();
      }

      String wanted = key.toLowerCase(Locale.ROOT);
      return Stream.of(values()).filter(quality -> quality.key().equals(wanted)).findFirst();
   }

   /** La calidad de una pieza forjada a mano en {@code taken} golpes de los {@code minimum} que hacían falta. */
   public static ForgeQuality of(int taken, int minimum) {
      if (minimum <= 0 || minimum == Integer.MAX_VALUE || taken <= 0) {
         return COMMON;
      }

      return byRatio((double)taken / minimum);
   }

   /** La calidad de una eficiencia ya calculada. Nunca devuelve obra maestra: esa no es de yunque. */
   public static ForgeQuality byRatio(double ratio) {
      for (ForgeQuality quality : new ForgeQuality[] { EXCEPTIONAL, GOOD, COMMON, POOR }) {
         if (ratio < quality.maxRatio) {
            return quality;
         }
      }

      return TERRIBLE;
   }
}
