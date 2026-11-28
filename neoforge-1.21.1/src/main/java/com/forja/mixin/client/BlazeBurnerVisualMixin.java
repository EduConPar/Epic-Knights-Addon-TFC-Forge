package com.forja.mixin.client;

import com.forja.client.BlackBlaze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * El blaze negro cuando Create dibuja el quemador con Flywheel, que es lo normal.
 *
 * <p>Flywheel solo rehace el modelo del blaze cuando le cambia el nivel de fuego o el bloque de encima, y
 * el aceite no es ninguna de las dos cosas: se le echa y se le acaba sin que nada de lo que él mira
 * cambie. Así que cuando el aceite entra o sale hay que engañarlo para que vuelva a preguntar por el
 * modelo, y ahí es donde le colamos el negro.
 *
 * <p>Se le miente con {@code validBlockAbove} y no con el nivel de fuego a propósito: el nivel lo vuelve
 * a leer él mismo un poco más abajo, para decidir si rehace las varas, y si se lo dejamos vacío revienta
 * a media función —el blaze se queda quieto, se duplica y acaba desapareciendo—. Este otro campo solo se
 * usa para comparar y lo sobrescribe acto seguido, así que mentirle no tiene consecuencias.
 */
@Mixin(targets = "com.simibubi.create.content.processing.burner.BlazeBurnerVisual", remap = false)
public class BlazeBurnerVisualMixin {
   @Shadow(remap = false)
   private boolean validBlockAbove;

   @Shadow(remap = false)
   private dev.engine_room.flywheel.lib.instance.TransformedInstance smallRods;

   @Shadow(remap = false)
   private dev.engine_room.flywheel.lib.instance.TransformedInstance largeRods;

   @Shadow(remap = false)
   private com.simibubi.create.content.processing.burner.ScrollInstance flame;

   @Unique
   private boolean forja$wasBlack;

   @Inject(method = "animate", at = @At("HEAD"), remap = false, require = 0)
   private void forja$negro(float partialTick, CallbackInfo info) {
      boolean black = BlackBlaze.burningBlack(BlackBlaze.burnerOf(this));
      if (black != this.forja$wasBlack) {
         this.forja$wasBlack = black;
         this.validBlockAbove = !this.validBlockAbove;
      }

      BlackBlaze.mark(black);
   }

   /**
    * Al terminar: teñir lo que rodea al blaze, y desdecirse del aviso.
    *
    * <p>Va aquí y no al entrar porque las varas y la llama puede que Create las acabe de crear dentro de
    * esta misma llamada. El aviso se borra para que valga solo para este quemador.
    */
   @Inject(method = "animate", at = @At("TAIL"), remap = false, require = 0)
   private void forja$alrededor(float partialTick, CallbackInfo info) {
      BlackBlaze.tint(this.smallRods, this.forja$wasBlack);
      BlackBlaze.tint(this.largeRods, this.forja$wasBlack);
      BlackBlaze.tint(this.flame, this.forja$wasBlack);
      BlackBlaze.mark(false);
   }
}
