package com.forja.compat.ponder;

import com.forja.compat.OiledBurner;
import com.forja.registry.ForjaItems;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * El aceite de forja y el blaze negro.
 *
 * <p>Escenario {@code assets/forja/ponder/blaze_negro.nbt}: un quemador en (2,1,2), la basin encima y la
 * prensa arriba del todo con su motor.
 */
public final class BlackBlazeScenes {
   private static final BlockPos BURNER = new BlockPos(2, 1, 2);
   private static final BlockPos BASIN = new BlockPos(2, 2, 2);
   /** Dentro de la escena el aceite no se gasta: dura lo que dure la animación. */
   private static final long FOREVER = Long.MAX_VALUE / 2;

   public static void oil(SceneBuilder scene, SceneBuildingUtil util) {
      scene.title("blaze_negro", "El aceite de forja");
      scene.configureBasePlate(0, 0, 5);
      scene.showBasePlate();
      scene.idle(10);

      scene.world().showSection(util.select().layersFrom(1), Direction.DOWN);
      scene.idle(20);

      scene.overlay().showText(80)
         .text("Una basin con la prensa encima hace las cabezas, y el fuego de abajo decide su calidad")
         .placeNearTarget()
         .pointAt(util.vector().centerOf(BASIN))
         .attachKeyFrame();
      scene.idle(90);

      scene.overlay().showText(80)
         .text("Con un pastel de blaze, el quemador llega a su tope y salen excepcionales")
         .colored(PonderPalette.BLUE)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(90);

      scene.world().createItemEntity(util.vector().topOf(BURNER).add(0, 1.0, 0), new Vec3(0, -0.2, 0),
         new ItemStack(ForjaItems.FORGE_OIL.get()));
      scene.idle(25);

      // Y se lo damos de verdad: el aceite se guarda pegado a la entidad de bloque, y aquí se le puede
      // poner a mano, así que el blaze se pone negro solo, con el mismo camino que en el juego.
      scene.world().modifyBlockEntity(BURNER, BlazeBurnerBlockEntity.class,
         burner -> burner.setData(OiledBurner.OILED_UNTIL.get(), FOREVER));
      scene.idle(10);

      scene.overlay().showText(90)
         .text("El aceite de forja no es combustible: se le echa a un quemador que ya esté a tope y lo lleva un escalón más allá")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(100);

      scene.overlay().showText(90)
         .text("Se nota porque el blaze arde negro. Mientras dure, lo que salga de la basin es obra maestra")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(100);

      scene.overlay().showText(90)
         .text("Dura cinco minutos, más que el pastel. Si el pastel se apaga antes, el negro se va: dale otro y vuelve")
         .colored(PonderPalette.RED)
         .placeNearTarget()
         .pointAt(util.vector().topOf(BURNER))
         .attachKeyFrame();
      scene.idle(100);
      scene.markAsFinished();
   }

   private BlackBlazeScenes() {
   }
}
