package com.forja.compat.ponder;

import com.forja.Forja;
import com.forja.registry.ForjaItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Las animaciones de este mod dentro del ponder de Create: la fragua y el blaze negro.
 *
 * <p>Se apuntan igual que las suyas, así que se abren con la misma tecla sobre la fragua o sobre el
 * aceite de forja. Los escenarios que salen en ellas están en {@code assets/forja/ponder/} y los fabrica
 * {@code tools/ponder_escenarios.py}, para que se puedan tocar sin abrir el juego.
 */
public class ForjaPonder implements PonderPlugin {

   /** Se apunta solo si Create está puesto; si no, ni esta clase se carga. */
   public static void register() {
      PonderIndex.addPlugin(new ForjaPonder());
   }

   @Override
   public String getModId() {
      return Forja.MOD_ID;
   }

   @Override
   public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
      var forja = helper.withKeyFunction(BuiltInRegistries.ITEM::getKey);

      // Los lingotes. Ponder busca las escenas por el objeto y no mira sus componentes, así que un
      // lingote al rojo y uno frío son el mismo para él: no se les puede dar escenas distintas. Se le
      // ponen las tres, y la de las calidades primero, que es la que se abre al pulsar.
      var ingots = com.forja.client.HotDecorator.items();
      forja.forComponents(ingots)
         .addStoryBoard("blaze_negro", QualityScenes::quality)
         .addStoryBoard("fragua", HearthScenes::heating)
         .addStoryBoard("fragua", HearthScenes::chimney);

      forja.forComponents(ForjaItems.HEARTH.get())
         .addStoryBoard("fragua", HearthScenes::heating)
         .addStoryBoard("fragua", HearthScenes::chimney);

      forja.forComponents(ForjaItems.ANVIL.get())
         .addStoryBoard("yunque", AnvilScenes::forging);

      // Primero de qué depende la calidad, y luego el aceite: el aceite solo se entiende sabiendo que
      // hay una escalera de calidades y que él es el último escalón.
      forja.forComponents(ForjaItems.FORGE_OIL.get())
         .addStoryBoard("blaze_negro", QualityScenes::quality)
         .addStoryBoard("blaze_negro", BlackBlazeScenes::oil);
   }
}
