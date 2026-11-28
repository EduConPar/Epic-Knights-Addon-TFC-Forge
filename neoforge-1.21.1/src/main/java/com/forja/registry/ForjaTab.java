package com.forja.registry;

import com.forja.Forja;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Una pestaña propia, que si no el yunque no hay quien lo encuentre. */
public final class ForjaTab {
   public static final DeferredRegister<CreativeModeTab> REGISTRY =
      DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Forja.MOD_ID);

   public static final Supplier<CreativeModeTab> TAB = REGISTRY.register("forja", () -> CreativeModeTab.builder()
      .title(Component.translatable("itemGroup.forja"))
      .icon(() -> new ItemStack(ForjaItems.HAMMER.get()))
      .displayItems((parameters, output) -> {
         output.accept(ForjaItems.ANVIL.get());
         output.accept(ForjaItems.HEARTH.get());
         output.accept(ForjaItems.HAMMER.get());
         output.accept(ForjaItems.DIAMOND_INGOT.get());
         output.accept(ForjaItems.FORGE_EMBER.get());
         output.accept(ForjaItems.FORGE_OIL.get());
         ForjaItems.DOUBLE_INGOTS.values().forEach(item -> output.accept(item.get()));
         // Un plano de cada, y una cabeza de cada en hierro para ver cómo quedan.
         for (var type : com.forja.metal.HeadType.values()) {
            output.accept(com.forja.item.PlanItem.of(ForjaItems.PLAN.get(), type));
         }


         // Una cabeza por metal: así salen todas en JEI, y no solo la de hierro.
         for (var type : com.forja.metal.HeadType.values()) {
            for (var metal : com.forja.metal.ForgeMetal.values()) {
               if (!metal.makesHeads() || type.weapon(metal).isEmpty()) {
                  continue;
               }

               var head = new ItemStack(ForjaItems.head(type));
               head.set(ForjaComponents.METAL.get(), metal.key());
               output.accept(head);
            }
         }

         joyeria(parameters, output);
      })
      .build());


   /**
    * La joyería: el libro, un plano de cada patrón y unas cuantas piezas de muestra.
    *
    * <p>Las piezas se construyen por el mismo camino que las del yunque, así que la pestaña es de paso una
    * prueba: si salen, es que engarzar funciona. Van dos escaleras a propósito —una de metales con la misma
    * calidad y una de calidades con el mismo metal— porque es lo que hace falta para ver de un vistazo que el
    * escalado es el que dice el diseño.
    *
    * <p>Todo esto solo aparece si Iron's Jewelry está puesto: sin él no hay joyas que ofrecer.
    */
   private static void joyeria(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
      if (!com.forja.compat.jewel.Jewelry.present()) {
         return;
      }

      var registries = parameters.holders();
      output.accept(com.forja.compat.jewel.Jewelry.guide());
      // Solo los patrones que la forja reconoce. Un patrón sin engarce no lo reconoce, y eso es justo lo que
      // son el anillo y la cadena simples que quedaron fuera del sistema: así no hay que repetir aquí su lista.
      com.forja.compat.jewel.Jewelry.patterns(registries).stream()
         .filter(pattern -> com.forja.compat.jewel.Jewelry.spec(pattern).isPresent())
         .forEach(pattern -> output.accept(com.forja.compat.jewel.Jewelry.planOf(pattern)));

      // El aro a medias, para verle la textura sin tener que forjar medio anillo.
      output.accept(com.forja.item.JewelBlankItem.of(
         ForjaItems.JEWEL_BLANK.get(), "irons_jewelry:gemset_ring", com.forja.metal.ForgeMetal.GOLD.key()));

      String anillo = "irons_jewelry:gemset_ring";
      String rubi = "irons_jewelry:ruby";
      // La escalera de metales, todos forjados igual: se ve lo que aporta el metal y nada más.
      for (var metal : com.forja.metal.ForgeMetal.values()) {
         acepta(output, com.forja.compat.jewel.Jewelry.sample(
            registries, anillo, metal.key(), rubi, com.forja.forge.ForgeQuality.COMMON));
      }

      // La escalera de calidades, todas en netherita: se ve lo que aporta la forja y nada más.
      for (var quality : com.forja.forge.ForgeQuality.values()) {
         acepta(output, com.forja.compat.jewel.Jewelry.sample(
            registries, "irons_jewelry:superior_gemset_ring",
            com.forja.metal.ForgeMetal.NETHERITE.key(), rubi, quality));
      }

      // Y un colgante, que van a otra ranura y conviene tener uno a mano.
      acepta(output, com.forja.compat.jewel.Jewelry.sample(
         registries, "irons_jewelry:simple_amulet", com.forja.metal.ForgeMetal.GOLD.key(),
         rubi, com.forja.forge.ForgeQuality.EXCEPTIONAL));
   }

   /** Solo lo que se haya podido construir: una muestra que falle no tiene por qué romper la pestaña. */
   private static void acepta(CreativeModeTab.Output output, ItemStack stack) {
      if (!stack.isEmpty()) {
         output.accept(stack);
      }
   }

   private ForjaTab() {
   }
}
