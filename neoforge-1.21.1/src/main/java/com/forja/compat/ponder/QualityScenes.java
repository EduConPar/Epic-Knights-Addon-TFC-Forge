package com.forja.compat.ponder;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * De qué depende que un arma salga buena o mala en la línea automática: del fuego que tenga la basin
 * debajo, y de nada más.
 *
 * <p>Comparte escenario con la del aceite ({@code blaze_negro.nbt}), porque es el mismo montaje: el
 * quemador, la basin y la prensa. Aquí se le va subiendo el fuego al quemador de verdad, cambiando su
 * estado, para que se vea el salto de una calidad a la siguiente.
 */
public final class QualityScenes {
   private static final BlockPos BURNER = new BlockPos(2, 1, 2);
   private static final BlockPos BASIN = new BlockPos(2, 2, 2);

   public static void quality(SceneBuilder scene, SceneBuildingUtil util) {
      scene.title("calidades", "De qué depende la calidad");
      scene.configureBasePlate(0, 0, 5);
      scene.showBasePlate();
      scene.idle(10);

      scene.world().showSection(util.select().layersFrom(1), Direction.DOWN);
      scene.idle(20);

      scene.world().createItemEntity(util.vector().topOf(BASIN).add(0, 0.5, 0), Vec3.ZERO,
         new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
      scene.idle(15);
      scene.overlay().showText(80)
         .text("Un lingote y su plano, prensados en la basin, dan la cabeza de un arma")
         .placeNearTarget()
         .pointAt(util.vector().centerOf(BASIN))
         .attachKeyFrame();
      scene.idle(90);

      scene.overlay().showText(80)
         .text("Que salga buena o mala no depende de la suerte: lo decide el fuego que tenga debajo")
         .colored(PonderPalette.BLUE)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(90);

      heat(scene, BlazeBurnerBlock.HeatLevel.FADING);
      scene.overlay().showText(70)
         .text("Con el quemador flojeando, la cabeza sale común")
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(80);

      heat(scene, BlazeBurnerBlock.HeatLevel.KINDLED);
      scene.overlay().showText(70)
         .text("Con el quemador a fuego normal, buena")
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(80);

      heat(scene, BlazeBurnerBlock.HeatLevel.SEETHING);
      scene.overlay().showText(70)
         .text("Con un pastel de blaze, excepcional: es el techo de lo que puede hacer un herrero")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(80);

      // Aquí se para: queda un escalón más, el del aceite, y ese tiene escena propia.
      scene.overlay().showText(90)
         .text("Todavía hay un escalón por encima, el de obra maestra, y lo da el aceite de forja")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(100);
      scene.markAsFinished();
   }

   /** Le cambia el fuego al quemador, que es lo que se está contando. */
   private static void heat(SceneBuilder scene, BlazeBurnerBlock.HeatLevel level) {
      scene.world().modifyBlock(BURNER, state -> state.setValue(BlazeBurnerBlock.HEAT_LEVEL, level), false);
      scene.idle(10);
   }

   private QualityScenes() {
   }
}
