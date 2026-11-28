package com.forja.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La mesa de joyería, cerrada: las joyas se hacen en el yunque.
 *
 * <p>Quitarle la receta no basta. Una mesa puede seguir existiendo en un mundo viejo, salir de un cofre de
 * estructura o ponerla alguien en creativo, y abriéndola se saltaría el sistema entero: daría joyas sin
 * forjar y por tanto sin calidad. Así que no se abre, y al que lo intente se le dice dónde ir.
 */
@Mixin(targets = "io.redspace.ironsjewelry.block.jewelcrafting_station.JewelcraftingStationBlock", remap = false)
public abstract class JewelcraftingStationMixin {

   @Inject(method = "useWithoutItem", at = @At("HEAD"), require = 0, cancellable = true)
   private void forja$closed(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
      CallbackInfoReturnable<InteractionResult> callback
   ) {
      if (!level.isClientSide()) {
         player.displayClientMessage(Component.translatable("forja.jewel.no_station"), true);
      }

      callback.setReturnValue(InteractionResult.SUCCESS);
   }
}
