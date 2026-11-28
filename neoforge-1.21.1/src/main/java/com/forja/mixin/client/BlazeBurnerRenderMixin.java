package com.forja.mixin.client;

import com.forja.client.BlackBlaze;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lo mismo para quien tenga Flywheel apagado y Create dibuje el quemador a la antigua.
 *
 * <p>Aquí no hay nada que forzar: cada cuadro se vuelve a pedir el modelo, así que basta con avisar de
 * cómo arde este quemador antes de que lo pida, y desdecirse al terminar para que no se lo lleve puesto
 * el siguiente.
 */
@Mixin(targets = "com.simibubi.create.content.processing.burner.BlazeBurnerRenderer", remap = false)
public class BlazeBurnerRenderMixin {

   @Inject(method = "renderSafe(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;"
      + "FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
      at = @At("HEAD"), remap = false, require = 0)
   private void forja$mira(BlazeBurnerBlockEntity burner, float partialTick, PoseStack pose,
                           MultiBufferSource buffers, int light, int overlay, CallbackInfo info) {
      BlackBlaze.mark(BlackBlaze.burningBlack(burner));
   }

   @Inject(method = "renderSafe(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;"
      + "FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
      at = @At("RETURN"), remap = false, require = 0)
   private void forja$suelta(BlazeBurnerBlockEntity burner, float partialTick, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay, CallbackInfo info) {
      BlackBlaze.mark(false);
   }
}
