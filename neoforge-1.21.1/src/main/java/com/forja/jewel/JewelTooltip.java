package com.forja.jewel;

import com.forja.forge.ForgeQuality;
import com.forja.registry.ForjaComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * La línea que le falta a la joya: con qué calidad se forjó y cuánto rinde por eso.
 *
 * <p>Hace falta porque los números que escribe Iron's Jewelry en su propio tooltip son los de sus datos,
 * o sea las bases <b>sin escalar</b>: el mod no sabe que la forja multiplica después. Antes de reescribirle
 * el tooltip entero —que es su formato y su trabajo— se le añade el factor debajo, que es lo que hace falta
 * para leer los suyos.
 */
public final class JewelTooltip {

   public static void register() {
      NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, JewelTooltip::onTooltip);
   }

   private static void onTooltip(ItemTooltipEvent event) {
      double factor = JewelScaling.of(event.getItemStack());
      if (factor == 1.0 && !event.getItemStack().has(ForjaComponents.QUALITY.get())) {
         return;
      }

      if (com.forja.compat.jewel.Jewelry.metalOf(event.getItemStack()).isEmpty()) {
         return;
      }

      ForgeQuality quality = ForgeQuality.of(event.getItemStack().get(ForjaComponents.QUALITY.get()))
         .orElse(ForgeQuality.COMMON);
      event.getToolTip().add(Component.translatable(
         "forja.jewel.scaling",
         Component.translatable("forja.quality." + quality.key()),
         String.format(java.util.Locale.ROOT, "%.2f", factor)
      ).withStyle(ChatFormatting.DARK_AQUA));
   }

   private JewelTooltip() {
   }
}
