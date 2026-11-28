package com.forja.jewel;

import com.forja.forge.ForgeQuality;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Una joya a medio engarzar: el patrón, el metal del aro y las gemas que ya lleva, cada una con la
 * calidad con la que se forjó.
 *
 * <p>Las gemas se ponen **de una en una**, y cada una es un forjado suyo con su propio calentón. La
 * calidad de la joya terminada es la **media** de todas: un engarce estropeado no arruina la pieza, pero
 * la baja, y una pieza de tres gemas pide tres forjados buenos seguidos.
 *
 * <p>La media se hace sobre lo que cada calidad <b>multiplica</b>, no sobre su posición en la lista, y
 * después se busca el escalón más cercano. Importa porque los escalones no están repartidos a distancias
 * iguales: de común a buena hay un 10 %, y de mala a común un 20 %.
 *
 * <p>Sin Minecraft dentro, para poder probarla.
 */
public record JewelProgress(String pattern, String metal, List<String> gems, List<String> qualities) {

   public JewelProgress(String pattern, String metal, List<String> gems, List<String> qualities) {
      this.pattern = pattern;
      this.metal = metal;
      this.gems = List.copyOf(gems);
      this.qualities = List.copyOf(qualities);
   }

   /** Una pieza empezada: patrón y metal elegidos, sin ninguna gema todavía. */
   public static JewelProgress start(String pattern, String metal) {
      return new JewelProgress(pattern, metal, List.of(), List.of());
   }

   /** Engarces ya puestos. */
   public int filled() {
      return this.gems.size();
   }

   /** La misma pieza con una gema más, forjada con esta calidad. */
   public JewelProgress with(String gem, ForgeQuality quality) {
      List<String> nextGems = new ArrayList<>(this.gems);
      List<String> nextQualities = new ArrayList<>(this.qualities);
      nextGems.add(gem);
      nextQualities.add(quality.key());
      return new JewelProgress(this.pattern, this.metal, nextGems, nextQualities);
   }

   /** Si ya están todos los engarces de una pieza de {@code sockets} huecos. */
   public boolean complete(int sockets) {
      return filled() >= sockets;
   }

   /**
    * La calidad de la pieza: la media de todas las de sus gemas.
    *
    * <p>Vacía da común, que es lo que vale una joya sin forjar. Nunca sale obra maestra porque ninguna
    * gema puede salir obra maestra a martillo: ésa solo la da la línea de Create, y por eso la joyería de
    * obra maestra es botín y no artesanía.
    */
   public ForgeQuality quality() {
      List<ForgeQuality> all = this.qualities.stream()
         .map(ForgeQuality::of)
         .flatMap(Optional::stream)
         .toList();
      if (all.isEmpty()) {
         return ForgeQuality.COMMON;
      }

      double average = all.stream().mapToDouble(ForgeQuality::damage).average().orElse(1.0);
      ForgeQuality closest = ForgeQuality.COMMON;
      double best = Double.MAX_VALUE;
      for (ForgeQuality quality : ForgeQuality.values()) {
         double distance = Math.abs(quality.damage() - average);
         if (distance < best) {
            best = distance;
            closest = quality;
         }
      }

      return closest;
   }

   /** Lo que rinde la pieza tal y como va: metal más forja. */
   public double multiplier() {
      return JewelTier.multiplierOf(this.metal, quality());
   }
}
