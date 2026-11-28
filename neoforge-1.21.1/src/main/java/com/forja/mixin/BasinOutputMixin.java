package com.forja.mixin;

import com.forja.compat.CreateQuality;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Le pone la calidad a las cabezas que salen de una basin de Create, según el fuego que tenga debajo.
 *
 * <p>La clase se nombra por cadena porque es de otro mod y aquí no se compila contra él. Solo se toca lo
 * que ya iba a salir: si no hay cabezas en la tanda, no hace nada.
 */
@Mixin(targets = "com.simibubi.create.content.processing.basin.BasinBlockEntity", remap = false)
public class BasinOutputMixin {

   @Inject(method = "acceptOutputs", at = @At("HEAD"), remap = false, require = 0)
   private void forja$quality(List<ItemStack> outputs, List<FluidStack> fluids, boolean simulate, CallbackInfoReturnable<Boolean> info) {
      BlockEntity basin = (BlockEntity)(Object)this;
      if (!simulate && basin.getLevel() != null && !basin.getLevel().isClientSide()) {
         CreateQuality.apply(basin.getLevel(), basin.getBlockPos(), outputs);
      }
   }
}
