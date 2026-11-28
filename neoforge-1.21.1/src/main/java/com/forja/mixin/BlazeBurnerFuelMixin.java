package com.forja.mixin;

import com.forja.compat.HeatSources;
import com.forja.compat.OiledBurner;
import com.forja.registry.ForjaItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Deja echarle aceite de forja a un quemador de Create que ya esté al rojo vivo.
 *
 * <p>El aceite no es un combustible más: no alarga lo que arde, sino que lo aviva por encima de lo que
 * Create sabe hacer durante unos minutos. Por eso solo lo admite si ya está en su nivel más alto, el del
 * pastel de blaze.
 */
@Mixin(targets = "com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity", remap = false)
public class BlazeBurnerFuelMixin {

   @Inject(method = "tryUpdateFuel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void forja$oil(ItemStack fuel, boolean forceOverflow, boolean simulate, CallbackInfoReturnable<Boolean> info) {
      if (!fuel.is(ForjaItems.FORGE_OIL.get())) {
         return;
      }

      BlockEntity burner = (BlockEntity)(Object)this;
      if (burner.getLevel() == null || HeatSources.of(burner.getBlockState()) < HeatSources.MAX) {
         // Sin el fuego del pastel de blaze debajo, el aceite no prende: se deja pasar como si nada.
         info.setReturnValue(false);
         return;
      }

      if (!simulate) {
         OiledBurner.oil(burner);
      }

      info.setReturnValue(true);
   }
}
