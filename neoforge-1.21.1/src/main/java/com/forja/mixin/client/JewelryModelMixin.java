package com.forja.mixin.client;

import io.redspace.ironsjewelry.core.data.JewelryData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Que la pieza a medio engarzar se dibuje como la joya que va a ser: el aro de su metal y las gemas que ya
 * lleva.
 *
 * <p>El renderizador de Iron's Jewelry lee la joya con {@link JewelryData#get} y la dibuja parte a parte.
 * Nuestra pieza no lleva sus datos —si los llevara se podría equipar y daría bonos—, así que aquí, solo al
 * dibujarla, se le dan unos de mentira sacados de su {@code forja:jewel}. El modelo del aro apunta a este
 * mismo renderizador (lo cambia {@code ForjaClient} si el mod está).
 *
 * <p>{@code require = 0} y el objetivo por nombre: sin Iron's Jewelry no se aplica y no pasa nada.
 */
@Mixin(targets = "io.redspace.ironsjewelry.client.JewelryAssetHandler", remap = false)
public abstract class JewelryModelMixin {

   @Redirect(
      method = { "makeBakedModelPreparations", "modelId" },
      at = @At(value = "INVOKE",
         target = "Lio/redspace/ironsjewelry/core/data/JewelryData;get(Lnet/minecraft/world/item/ItemStack;)Lio/redspace/ironsjewelry/core/data/JewelryData;"),
      require = 0
   )
   private JewelryData forja$blank(ItemStack stack) {
      var level = Minecraft.getInstance().level;
      if (level != null && stack.getItem() instanceof com.forja.item.JewelBlankItem) {
         var work = com.forja.item.JewelBlankItem.progress(stack);
         if (work.isPresent()) {
            var data = com.forja.compat.jewel.Jewelry.renderable(level.registryAccess(), work.get());
            if (data.isPresent()) {
               return data.get();
            }
         }
      }

      return JewelryData.get(stack);
   }
}
