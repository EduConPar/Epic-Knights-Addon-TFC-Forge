package com.forja.mixin.client;

import com.forja.client.BlackBlaze;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El único sitio donde Create elige qué blaze dibujar; por aquí pasan sus dos motores de dibujo.
 *
 * <p>Si el quemador que se está dibujando lleva aceite —lo ha dicho quien sabía su posición, justo
 * antes—, se devuelve el blaze negro en lugar del suyo.
 */
@Mixin(targets = "com.simibubi.create.content.processing.burner.BlazeBurnerRenderer", remap = false)
public class BlazeBurnerModelMixin {

   @Inject(method = "getBlazeModel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void forja$negro(BlazeBurnerBlock.HeatLevel heat, boolean blockAbove,
                                   CallbackInfoReturnable<PartialModel> info) {
      PartialModel black = BlackBlaze.take(blockAbove);
      if (black != null) {
         info.setReturnValue(black);
      }
   }
}
