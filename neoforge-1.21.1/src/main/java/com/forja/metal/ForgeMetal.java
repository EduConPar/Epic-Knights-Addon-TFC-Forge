package com.forja.metal;

import com.forja.compat.HeatSources;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Los metales que se trabajan en el yunque.
 *
 * <p>Solo los de Minecraft: hierro, oro, diamante y netherita. Nada de aleaciones ni de metales de
 * otros mods. Los lingotes de hierro y oro son los de siempre, del horno; el de diamante es propio,
 * porque no existe en ningún sitio.
 *
 * <p>Cada metal sabe cómo se llama en Epic Knights y en Epic Fight, que es lo que hace falta para saber
 * qué arma sale de una cabeza: Epic Fight dice {@code golden} donde Epic Knights dice {@code gold}.
 */
public enum ForgeMetal {
   IRON("iron", 0xD8D8D8, "c:ingots/iron", HeatSources.LOW, "iron", "iron"),
   GOLD("gold", 0xF2CF4A, "c:ingots/gold", HeatSources.LOW, "gold", "golden"),
   /** Propio: se hace en la mesa. Aguanta calor de verdad antes de dejarse trabajar. */
   DIAMOND("diamond", 0x6FE3D9, "forja:ingots/diamond", HeatSources.HIGH, "diamond", "diamond"),
   /** No hace cabezas: solo sirve para reforzar un arma de diamante, y pide el calor máximo. */
   NETHERITE("netherite", 0x4D494D, "c:ingots/netherite", HeatSources.MAX, "netherite", "netherite");

   private final String key;
   private final int color;
   private final TagKey<Item> ingots;
   private final int minHeat;
   private final String epicKnights;
   private final String epicFight;

   ForgeMetal(String key, int color, String ingots, int minHeat, String epicKnights, String epicFight) {
      this.key = key;
      this.color = color;
      this.ingots = TagKey.create(Registries.ITEM, ResourceLocation.parse(ingots));
      this.minHeat = minHeat;
      this.epicKnights = epicKnights;
      this.epicFight = epicFight;
   }

   public String key() {
      return this.key;
   }

   public int color() {
      return this.color;
   }

   /** El calor mínimo que hace falta debajo de la fragua para ponerlo al rojo. */
   public int minHeat() {
      return this.minHeat;
   }

   /** Cómo lo llama Epic Knights en sus ids de arma, o vacío si no tiene armas de este metal. */
   public Optional<String> epicKnights() {
      return Optional.ofNullable(this.epicKnights);
   }

   /** Cómo lo llama Epic Fight, o vacío. */
   public Optional<String> epicFight() {
      return Optional.ofNullable(this.epicFight);
   }

   /** Si con él se forjan cabezas. La netherita solo refuerza. */
   public boolean makesHeads() {
      return this != NETHERITE;
   }

   public boolean isIngot(ItemStack stack) {
      return !stack.isEmpty() && stack.is(this.ingots);
   }

   /** El metal de un lingote suelto, si lo es de alguno. */
   public static Optional<ForgeMetal> ofIngot(ItemStack stack) {
      return Stream.of(values()).filter(metal -> metal.isIngot(stack)).findFirst();
   }

   public static Optional<ForgeMetal> of(String key) {
      if (key == null) {
         return Optional.empty();
      }

      String wanted = key.toLowerCase(Locale.ROOT);
      return Stream.of(values()).filter(metal -> metal.key.equals(wanted)).findFirst();
   }
}
