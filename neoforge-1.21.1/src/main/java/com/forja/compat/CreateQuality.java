package com.forja.compat;

import com.forja.forge.ForgeQuality;
import com.forja.item.HeadItem;
import com.forja.item.QualityEffects;
import com.forja.metal.ForgeMetal;
import com.forja.plan.ReinforcementTable;
import com.forja.registry.ForjaComponents;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * La calidad de lo que sale de una basin de Create.
 *
 * <p>Dos cosas distintas salen de ahí, y no se tratan igual:
 *
 * <ul>
 *   <li><b>Cabezas de arma</b>: son piezas nuevas, así que la calidad la decide el fuego. Quemador
 *       flojeando, común; normal, buena; con pastel de blaze, excepcional; y con aceite, obra maestra.</li>
 *   <li><b>Piezas reforjadas a netherita</b>: ahí no se está fabricando nada, se está mejorando algo que
 *       ya existía. Se queda con todo lo que traía —encantamientos, desgaste, nombre— y con su calidad;
 *       el aceite le sube un escalón, y a una obra maestra ya no le sube nada.</li>
 * </ul>
 */
public final class CreateQuality {

   /** Pone lo que corresponda a cada cosa que salga de una tanda. */
   public static void apply(Level level, BlockPos basin, List<ItemStack> outputs) {
      BlockPos burner = basin.below();
      boolean oiled = OiledBurner.isOiled(level, burner);
      ForgeQuality fromFire = null;

      for (ItemStack stack : outputs) {
         if (stack.getItem() instanceof HeadItem) {
            if (stack.get(ForjaComponents.QUALITY.get()) == null) {
               if (fromFire == null) {
                  fromFire = qualityOf(level, burner);
               }

               stack.set(ForjaComponents.QUALITY.get(), fromFire.key());
            }
         } else if (ReinforcementTable.isResult(stack.getItem())) {
            reforge(stack, oiled);
         }
      }
   }

   /**
    * Una pieza reforjada se queda con lo que traía la de antes.
    *
    * <p>Se le copia todo lo que llevaba encima: encantamientos, desgaste, nombre, adornos. Lo único que
    * se cambia a mano es el metal, que ahora es netherita, y la calidad si hubo aceite.
    */
   private static void reforge(ItemStack result, boolean oiled) {
      ItemStack source = BasinInputs.sourceOf(result);
      if (source.isEmpty()) {
         return;
      }

      result.applyComponents(source.getComponentsPatch());
      if (source.get(ForjaComponents.METAL.get()) != null) {
         result.set(ForjaComponents.METAL.get(), ForgeMetal.NETHERITE.key());
      }

      if (oiled) {
         result.set(ForjaComponents.QUALITY.get(), QualityEffects.of(source).next().key());
      }
   }

   /** La calidad que da el fuego que hay en esta posición. */
   private static ForgeQuality qualityOf(Level level, BlockPos burner) {
      int heat = HeatSources.of(level.getBlockState(burner));
      if (heat >= HeatSources.MAX) {
         return OiledBurner.isOiled(level, burner) ? ForgeQuality.MASTERWORK : ForgeQuality.EXCEPTIONAL;
      }

      return heat >= HeatSources.HIGH ? ForgeQuality.GOOD : ForgeQuality.COMMON;
   }

   private CreateQuality() {
   }
}
