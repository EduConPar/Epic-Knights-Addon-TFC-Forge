package com.forja.mixin;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lo que una joya entrega, escalado por su metal y por lo bien que se forjó.
 *
 * <p>Iron's Jewelry saca los modificadores de atributo de sus propios datos, y esos datos están aplanados
 * a uno a propósito ({@code tools/joyeria.py}): el escalado entero se hace aquí, que es el único sitio que
 * tiene delante la joya concreta y puede leerle la calidad.
 *
 * <p>La cuenta es la del diseño: <b>base de la gema × (metal + calidad de forja)</b>. El metal va de 0,50
 * —cobre— a 1,50 —netherita—, y la forja suma de −0,25 a +0,25, así que una joya rinde entre un cuarto y
 * un 175 % de su base.
 *
 * <p>{@code require = 0} y el objetivo por nombre porque el mod puede no estar: sin él, este mixin no se
 * aplica y no pasa nada. Los tipos de la firma sí van completos —Mixin compara el descriptor exacto y
 * rechaza el método si se ponen como {@code Object}—, así que Curios tiene que estar en {@code libs/}.
 */
@Mixin(targets = "io.redspace.ironsjewelry.item.CurioBaseItem", remap = false)
public abstract class JewelryAttributesMixin {

   @Inject(method = "getAttributeModifiers", at = @At("RETURN"), require = 0, cancellable = true)
   private void forja$scale(
      top.theillusivec4.curios.api.SlotContext slot, net.minecraft.resources.ResourceLocation id, ItemStack stack,
      CallbackInfoReturnable<Multimap<Holder<Attribute>, AttributeModifier>> callback
   ) {
      Multimap<Holder<Attribute>, AttributeModifier> original = callback.getReturnValue();
      if (original == null || original.isEmpty()) {
         return;
      }

      double factor = com.forja.jewel.JewelScaling.of(stack);
      if (factor == 1.0) {
         return;
      }

      Multimap<Holder<Attribute>, AttributeModifier> scaled = ArrayListMultimap.create();
      original.forEach((attribute, modifier) -> scaled.put(attribute, new AttributeModifier(
         modifier.id(), modifier.amount() * factor, modifier.operation()
      )));
      callback.setReturnValue(scaled);
   }
}
