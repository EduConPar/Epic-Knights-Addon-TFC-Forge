package com.forja.item;

import com.forja.Forja;
import com.forja.forge.ForgeQuality;
import com.forja.registry.ForjaComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Lo que la calidad le hace a un objeto: más daño, más aguante y, si es herramienta, más velocidad.
 *
 * <p>Nada de esto toca el objeto en sí. La calidad es un componente y los bonos se calculan al vuelo,
 * así que si se cambia el balance en {@link ForgeQuality} lo notan también las armas ya forjadas.
 */
public final class QualityEffects {

   public static void register() {
      NeoForge.EVENT_BUS.addListener(ItemAttributeModifierEvent.class, QualityEffects::onAttributes);
      NeoForge.EVENT_BUS.addListener(PlayerEvent.BreakSpeed.class, QualityEffects::onBreakSpeed);
      NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, QualityEffects::onTooltip);
   }

   /** La calidad de un objeto; un arma que no ha pasado por el yunque cuenta como común. */
   public static ForgeQuality of(ItemStack stack) {
      String key = stack.get(ForjaComponents.QUALITY.get());
      return key == null ? ForgeQuality.COMMON : ForgeQuality.of(key).orElse(ForgeQuality.COMMON);
   }

   /**
    * La calidad escala lo que la pieza ya trae: el daño de un arma, y la armadura y la dureza de una
    * pieza de armadura. Una obra maestra da un 25 % más que una común del mismo material y una muy mala un
    * 25 % menos. Para eso se suman los modificadores que la pieza trae de fábrica para ese atributo y ese
    * hueco, y se le añade otro, positivo o negativo, con la parte que le toca.
    */
   private static void onAttributes(ItemAttributeModifierEvent event) {
      ForgeQuality quality = of(event.getItemStack());
      if (quality == ForgeQuality.COMMON || quality.damage() == 1.0) {
         return;
      }

      var defaults = event.getDefaultModifiers().modifiers();
      for (var attribute : java.util.List.of(Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS)) {
         java.util.Map<EquipmentSlotGroup, Double> bySlot = new java.util.LinkedHashMap<>();
         for (var entry : defaults) {
            if (entry.attribute().is(attribute) && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE) {
               bySlot.merge(entry.slot(), entry.modifier().amount(), Double::sum);
            }
         }

         bySlot.forEach((slot, base) -> {
            if (base > 0.0) {
               ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                  Forja.MOD_ID, "forge_quality/" + attribute.unwrapKey().map(key -> key.location().getPath()).orElse("attr")
               );
               event.addModifier(attribute, new AttributeModifier(id, base * (quality.damage() - 1.0), AttributeModifier.Operation.ADD_VALUE), slot);
            }
         });
      }
   }

   private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
      ForgeQuality quality = of(event.getEntity().getMainHandItem());
      if (quality != ForgeQuality.COMMON) {
         event.setNewSpeed(event.getNewSpeed() * (float)quality.efficiency());
      }
   }

   private static void onTooltip(ItemTooltipEvent event) {
      String key = event.getItemStack().get(ForjaComponents.QUALITY.get());
      if (key != null) {
         ForgeQuality quality = of(event.getItemStack());
         ChatFormatting color = switch (quality) {
            case MASTERWORK -> ChatFormatting.GOLD;
            case EXCEPTIONAL -> ChatFormatting.LIGHT_PURPLE;
            case GOOD -> ChatFormatting.AQUA;
            case COMMON -> ChatFormatting.WHITE;
            case POOR -> ChatFormatting.GRAY;
            case TERRIBLE -> ChatFormatting.DARK_RED;
         };
         event.getToolTip().add(1, Component.translatable("forja.quality." + quality.key()).withStyle(color));
      }

      Integer heat = event.getItemStack().get(ForjaComponents.HEAT.get());
      if (heat != null && heat > 0) {
         event.getToolTip().add(Component.translatable("forja.heat.charges", heat).withStyle(ChatFormatting.RED));
      }
   }

   /**
    * Cuánto desgaste le llega de verdad a una pieza: en las buenas, cada punto puede ahorrarse; en las
    * malas, puede contar doble.
    * Lo llama el mixin sobre el cálculo de durabilidad de Minecraft.
    */
   public static int durabilityDamage(ItemStack stack, int damage, RandomSource random) {
      if (damage <= 0 || stack.get(ForjaComponents.QUALITY.get()) == null) {
         return damage;
      }

      ForgeQuality quality = of(stack);
      int result = 0;
      for (int i = 0; i < damage; i++) {
         if (random.nextDouble() < quality.durability()) {
            continue;
         }

         result += random.nextDouble() < quality.extraWear() ? 2 : 1;
      }

      return result;
   }

   private QualityEffects() {
   }
}
