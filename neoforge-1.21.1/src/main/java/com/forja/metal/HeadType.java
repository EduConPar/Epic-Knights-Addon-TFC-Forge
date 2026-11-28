package com.forja.metal;

import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Las cabezas que salen del yunque: una por arma de Epic Knights y de Epic Fight.
 *
 * <p>Cada una dice su forma —de la que salen las reglas y la textura—, cuántos lingotes pide y cuántas
 * empuñaduras lleva el arma montada. La forma copia la pieza equivalente de TerraFirmaCraft: el estilete
 * se forja como un cuchillo, la pica como una jabalina.
 */
public enum HeadType {
   // --- Epic Knights ---
   STYLET("stylet", Form.KNIFE, 1, 1, Mod.EPIC_KNIGHTS),
   SHORTSWORD("shortsword", Form.SWORD, 1, 1, Mod.EPIC_KNIGHTS),
   KATZBALGER("katzbalger", Form.SWORD, 1, 1, Mod.EPIC_KNIGHTS),
   ESTOC("estoc", Form.SWORD, 1, 1, Mod.EPIC_KNIGHTS),
   BASTARDSWORD("bastardsword", Form.SWORD, 1, 1, Mod.EPIC_KNIGHTS),
   FLAMEBLADEDSWORD("flamebladedsword", Form.SWORD, 1, 1, Mod.EPIC_KNIGHTS),
   CLAYMORE("claymore", Form.GREATSWORD, 2, 1, Mod.EPIC_KNIGHTS),
   ZWEIHANDER("zweihander", Form.GREATSWORD, 2, 1, Mod.EPIC_KNIGHTS),
   HEAVYMACE("heavymace", Form.MACE, 2, 1, Mod.EPIC_KNIGHTS),
   MORGENSTERN("morgenstern", Form.MACE, 1, 1, Mod.EPIC_KNIGHTS),
   CHAINMORGENSTERN("chainmorgenstern", Form.MACE, 1, 1, Mod.EPIC_KNIGHTS),
   HEAVYWARHAMMER("heavywarhammer", Form.HAMMER, 2, 1, Mod.EPIC_KNIGHTS),
   LUCERNHAMMER("lucernhammer", Form.HAMMER, 1, 2, Mod.EPIC_KNIGHTS),
   LOCHABERAXE("lochaberaxe", Form.AXE, 2, 2, Mod.EPIC_KNIGHTS),
   CONCAVEHALBERD("concavehalberd", Form.AXE, 2, 2, Mod.EPIC_KNIGHTS),
   PIKE("pike", Form.JAVELIN, 1, 2, Mod.EPIC_KNIGHTS),
   AHLSPIESS("ahlspiess", Form.JAVELIN, 1, 2, Mod.EPIC_KNIGHTS),
   RANSEUR("ranseur", Form.JAVELIN, 1, 2, Mod.EPIC_KNIGHTS),
   GUISARME("guisarme", Form.JAVELIN, 1, 2, Mod.EPIC_KNIGHTS),
   CHIVALRYLANCE("chivalrylance", Form.JAVELIN, 1, 2, Mod.EPIC_KNIGHTS),
   // --- Epic Fight ---
   DAGGER("dagger", Form.KNIFE, 1, 1, Mod.EPIC_FIGHT),
   LONGSWORD("longsword", Form.SWORD, 1, 1, Mod.EPIC_FIGHT),
   TACHI("tachi", Form.SWORD, 1, 1, Mod.EPIC_FIGHT),
   GREATSWORD("greatsword", Form.GREATSWORD, 2, 1, Mod.EPIC_FIGHT),
   SPEAR("spear", Form.JAVELIN, 1, 2, Mod.EPIC_FIGHT),
   /** La uchigatana de Epic Fight no va por metales: es una sola, de hierro. */
   UCHIGATANA("uchigatana", Form.SWORD, 1, 1, Mod.EPIC_FIGHT);

   /** De qué mod es el arma que sale. */
   public enum Mod {
      EPIC_KNIGHTS("magistuarmory"),
      EPIC_FIGHT("epicfight");

      public final String namespace;

      Mod(String namespace) {
         this.namespace = namespace;
      }
   }

   /** La pieza de TFC a la que se parece, que decide las reglas y la textura. */
   public enum Form {
      KNIFE(rule(ForgeStep.DRAW, ForgeOrder.THIRD_LAST), rule(ForgeStep.DRAW, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST)),
      SWORD(rule(ForgeStep.BEND, ForgeOrder.THIRD_LAST), rule(ForgeStep.BEND, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST)),
      GREATSWORD(rule(ForgeStep.BEND, ForgeOrder.THIRD_LAST), rule(ForgeStep.DRAW, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST)),
      MACE(rule(ForgeStep.SHRINK, ForgeOrder.NOT_LAST), rule(ForgeStep.BEND, ForgeOrder.NOT_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST)),
      HAMMER(rule(ForgeStep.SHRINK, ForgeOrder.NOT_LAST), rule(ForgeStep.PUNCH, ForgeOrder.LAST)),
      AXE(rule(ForgeStep.UPSET, ForgeOrder.THIRD_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.SECOND_LAST), rule(ForgeStep.PUNCH, ForgeOrder.LAST)),
      JAVELIN(rule(ForgeStep.DRAW, ForgeOrder.THIRD_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST));

      private final List<ForgeRule> rules;

      Form(ForgeRule... rules) {
         this.rules = List.of(rules);
      }

      public List<ForgeRule> rules() {
         return this.rules;
      }

      private static ForgeRule rule(ForgeStep step, ForgeOrder order) {
         return new ForgeRule(step, order);
      }
   }

   private final String key;
   private final Form form;
   private final int ingots;
   private final int hilts;
   private final Mod mod;

   HeadType(String key, Form form, int ingots, int hilts, Mod mod) {
      this.key = key;
      this.form = form;
      this.ingots = ingots;
      this.hilts = hilts;
      this.mod = mod;
   }

   public String key() {
      return this.key;
   }

   public Form form() {
      return this.form;
   }

   /** Lingotes que pide: 1 o 2. Con 2 hay que soldar antes un lingote doble. */
   public int ingots() {
      return this.ingots;
   }

   /** Empuñaduras que lleva el arma montada: 2 en las de asta. */
   public int hilts() {
      return this.hilts;
   }

   /** El id del arma que sale de esta cabeza en este metal, exista o no el objeto. */
   public Optional<ResourceLocation> weaponId(ForgeMetal metal) {
      if (this == UCHIGATANA) {
         return metal == ForgeMetal.IRON ? Optional.of(id("uchigatana")) : Optional.empty();
      }

      Optional<String> prefix = this.mod == Mod.EPIC_KNIGHTS ? metal.epicKnights() : metal.epicFight();
      return prefix.map(name -> id(name + "_" + this.key));
   }

   /** El arma, si su mod está instalado y la registra. */
   public Optional<Item> weapon(ForgeMetal metal) {
      return weaponId(metal)
         .map(BuiltInRegistries.ITEM::get)
         .filter(item -> item != Items.AIR);
   }

   private ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath(this.mod.namespace, path);
   }

   /** La cabeza y el metal de un arma forjable, si lo es. Para saber qué refuerza la netherita. */
   public static Optional<Pair> ofWeapon(Item weapon) {
      for (HeadType type : values()) {
         for (ForgeMetal metal : ForgeMetal.values()) {
            if (type.weapon(metal).filter(item -> item == weapon).isPresent()) {
               return Optional.of(new Pair(type, metal));
            }
         }
      }

      return Optional.empty();
   }

   public record Pair(HeadType type, ForgeMetal metal) {
   }
}
