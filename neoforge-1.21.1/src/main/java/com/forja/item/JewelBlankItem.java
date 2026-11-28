package com.forja.item;

import com.forja.jewel.JewelProgress;
import com.forja.registry.ForjaComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Una joya a medio engarzar: el aro ya forjado, esperando sus piedras.
 *
 * <p>Sale del primer forjado y vuelve al yunque tantas veces como engarces le queden. No da ningún bono
 * —todavía no es una joya— y lleva escrito por dónde va: qué gemas tiene puestas y cómo van saliendo.
 *
 * <p>Que sea un objeto aparte y no la joya de Iron's Jewelry a medio hacer es a propósito: así una pieza
 * sin terminar no puede equiparse ni pasar por joya buena en una mesa de crafteo.
 */
public class JewelBlankItem extends Item {
   public JewelBlankItem(Properties properties) {
      super(properties);
   }

   /** Por dónde va la pieza, si esta pila es una. */
   public static java.util.Optional<JewelProgress> progress(ItemStack stack) {
      return java.util.Optional.ofNullable(stack.get(ForjaComponents.JEWEL.get()));
   }

   /** Una pieza recién empezada con este patrón y este metal. */
   public static ItemStack of(Item item, String pattern, String metal) {
      ItemStack stack = new ItemStack(item);
      stack.set(ForjaComponents.JEWEL.get(), JewelProgress.start(pattern, metal));
      return stack;
   }

   @Override
   public Component getName(ItemStack stack) {
      return progress(stack)
         .<Component>map(work -> Component.translatable("forja.jewel.blank", Component.translatable(nameKey(work))))
         .orElseGet(() -> super.getName(stack));
   }

   /**
    * El nombre del patrón tal y como lo escribe Iron's Jewelry: {@code pattern.irons_jewelry.gemset_ring}
    * —su {@code descriptionId}; con {@code item.} delante no existe y salía la clave tal cual—.
    * Se arma a mano en vez de preguntárselo al mod para que el item siga teniendo nombre sin él puesto.
    */
   private static String nameKey(JewelProgress work) {
      String id = work.pattern();
      int colon = id.indexOf(':');
      return colon < 0 ? id : "pattern." + id.substring(0, colon) + "." + id.substring(colon + 1);
   }

   @Override
   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
      progress(stack).ifPresent(work -> {
         lines.add(Component.translatable("forja.jewel.metal", Component.translatable("forja.metal." + work.metal()))
            .withStyle(ChatFormatting.GRAY));
         if (work.filled() == 0) {
            lines.add(Component.translatable("forja.jewel.empty").withStyle(ChatFormatting.DARK_GRAY));
            return;
         }

         for (int i = 0; i < work.filled(); i++) {
            lines.add(Component.translatable(
               "forja.jewel.gem",
               Component.translatable(nameKeyOf(work.gems().get(i))),
               Component.translatable("forja.quality." + work.qualities().get(i))
            ).withStyle(ChatFormatting.DARK_GRAY));
         }

         lines.add(Component.translatable("forja.jewel.average",
            Component.translatable("forja.quality." + work.quality().key())).withStyle(ChatFormatting.GRAY));
      });
   }

   private static String nameKeyOf(String material) {
      int colon = material.indexOf(':');
      return colon < 0 ? material : "material." + material.substring(0, colon) + "." + material.substring(colon + 1);
   }
}
