package com.forja.jewel;

import java.util.Locale;
import java.util.Map;

/**
 * Los escalones de metal de la joyería, y lo que multiplica cada uno.
 *
 * <p>La joya la decide entre dos cosas: **el metal dice cuánto rinde** y **la gema dice qué hace**. A ese
 * multiplicador se le suma la calidad con la que se forjó, así que va de 0,25 —cobre mal forjado— a 1,75
 * —netherita obra maestra—.
 *
 * <p>Es la misma escalera que las armas: hierro, oro, diamante y netherita, con el cobre y las aleaciones
 * de Create rellenando por abajo. Un jugador aprende una sola escalera de materiales en todo el servidor.
 *
 * <p>Sin Minecraft dentro: se pregunta por el nombre del metal, así que se puede probar sin el juego.
 */
public enum JewelTier {
   POOR(0.50),
   COMMON(0.75),
   GOOD(1.00),
   FINE(1.25),
   SUPREME(1.50);

   /**
    * Qué escalón es cada metal. Lo que no esté aquí no sirve para joyería.
    *
    * <p>El lingote de diamante entra con sus dos nombres: {@code diamond} es como lo llama la forja y
    * {@code diamond_ingot} es como se llama su material de joyería, que hubo que registrar aparte porque el
    * mod no lo conocía.
    */
   private static final Map<String, JewelTier> METALS = Map.of(
      "copper", POOR,
      "brass", POOR,
      "iron", COMMON,
      "bronze", COMMON,
      "gold", GOOD,
      "diamond", FINE,
      "diamond_ingot", FINE,
      "netherite", SUPREME
   );

   /**
    * El material de joyería de cada metal de la forja, que no siempre se llama igual: el de diamante es
    * nuestro y vive en nuestro espacio de nombres.
    */
   private static final Map<String, String> MATERIALS = Map.of(
      "iron", "irons_jewelry:iron",
      "gold", "irons_jewelry:gold",
      "diamond", "forja:diamond_ingot",
      "netherite", "irons_jewelry:netherite"
   );

   /** El material de joyería que le corresponde a un metal de la forja. */
   public static java.util.Optional<String> materialOf(String metal) {
      return java.util.Optional.ofNullable(MATERIALS.get(metal == null ? "" : metal.toLowerCase(Locale.ROOT)));
   }

   private final double multiplier;

   JewelTier(double multiplier) {
      this.multiplier = multiplier;
   }

   public double multiplier() {
      return this.multiplier;
   }

   public String key() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   /** El escalón de un metal, o vacío si ese material no vale para joyería. */
   public static java.util.Optional<JewelTier> of(String metal) {
      return java.util.Optional.ofNullable(METALS.get(metal == null ? "" : metal.toLowerCase(Locale.ROOT)));
   }

   /**
    * Lo que multiplica una joya de este metal forjada con esta calidad.
    *
    * <p>Se **suma**, no se multiplica: así lo mal forjado duele de verdad y lo bien forjado no se
    * dispara. Una joya sin forjar cuenta como común, igual que un arma.
    */
   public static double multiplierOf(String metal, com.forja.forge.ForgeQuality quality) {
      double base = of(metal).map(JewelTier::multiplier).orElse(COMMON.multiplier);
      return Math.max(0.0, base + (quality == null ? 0.0 : quality.damage() - 1.0));
   }
}
