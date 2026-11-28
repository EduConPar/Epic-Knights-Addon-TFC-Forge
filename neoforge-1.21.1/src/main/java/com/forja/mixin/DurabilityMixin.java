package com.forja.mixin;

import com.forja.item.QualityEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La durabilidad de la calidad, encima de la de Irrompibilidad.
 *
 * <p>Minecraft decide aquí cuánto desgaste le llega a un objeto después de sus encantamientos; se
 * entra al final, con ese número ya calculado, y cada punto tiene su probabilidad de ahorrarse.
 */
@Mixin(EnchantmentHelper.class)
public class DurabilityMixin {

   @Inject(method = "processDurabilityChange", at = @At("RETURN"), cancellable = true)
   private static void forja$quality(ServerLevel level, ItemStack stack, int damage, CallbackInfoReturnable<Integer> info) {
      info.setReturnValue(QualityEffects.durabilityDamage(stack, info.getReturnValueI(), level.getRandom()));
   }
}
