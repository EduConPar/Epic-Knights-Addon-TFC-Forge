package com.forja.mixin;

import io.redspace.ironsjewelry.core.data.BonusInstance;
import io.redspace.ironsjewelry.core.data.JewelryData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lo mismo que {@link JewelryAttributesMixin} pero para las habilidades: las espinas de la amatista, la
 * curación del ónice, el empujón del hierro.
 *
 * <p>Iron's Jewelry las recoge todas por un solo embudo, {@code Utils.getEquippedBonuses}, que junta los
 * bonos de todas las joyas puestas y pierde por el camino de qué pieza salió cada uno. Aquí se rehace esa
 * lista pieza a pieza, para saber qué calidad le toca a cada bono antes de mezclarlos.
 *
 * <p>Lo que se escala es la <b>calidad</b> del bono, que es el número por el que el mod multiplica todo lo
 * que hace. Las recargas llevan su {@code scalar} a cero —eso lo pone {@code tools/joyeria.py}—, así que
 * una joya mejor pega más fuerte pero <b>no</b> dispara más a menudo: la cadencia la decide el patrón y
 * solo el patrón.
 */
@Mixin(targets = "io.redspace.ironsjewelry.utils.Utils", remap = false)
public abstract class JewelryBonusesMixin {

   @Inject(method = "getEquippedBonuses", at = @At("HEAD"), require = 0, cancellable = true)
   private static void forja$scale(Player player, CallbackInfoReturnable<List<BonusInstance>> callback) {
      List<ItemStack> worn = io.redspace.ironsjewelry.utils.Utils.getEquippedJewelry(player);
      if (worn.isEmpty()) {
         return;
      }

      List<BonusInstance> scaled = new ArrayList<>();
      for (ItemStack stack : worn) {
         if (!JewelryData.has(stack)) {
            continue;
         }

         double factor = com.forja.jewel.JewelScaling.of(stack);
         for (BonusInstance bonus : JewelryData.get(stack).getBonuses()) {
            scaled.add(factor == 1.0 ? bonus : new BonusInstance(
               bonus.bonusType(), bonus.quality() * factor, bonus.parameter(), bonus.cooldown()
            ));
         }
      }

      callback.setReturnValue(scaled);
   }
}
