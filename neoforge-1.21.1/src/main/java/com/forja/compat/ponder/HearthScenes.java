package com.forja.compat.ponder;

import com.forja.forge.Chimney;
import com.forja.registry.ForjaItems;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Las dos escenas de la fragua: para qué sirve, y cómo subirle el calor con una chimenea.
 *
 * <p>El escenario es {@code assets/forja/ponder/fragua.nbt}: peana de piedra, lava, la fragua en (2,2,2)
 * mirando al sur, y la chimenea entera encima. La escena va enseñando trozos poco a poco, así que lo que
 * el jugador ve montarse es el orden en que tiene que construirlo él.
 */
public final class HearthScenes {
   private static final BlockPos LAVA = new BlockPos(2, 1, 2);
   private static final BlockPos HEARTH = new BlockPos(2, 2, 2);

   /** Primera escena: la fragua pone el metal al rojo, y sin lava debajo no hace nada. */
   public static void heating(SceneBuilder scene, SceneBuildingUtil util) {
      scene.title("fragua", "Poner el metal al rojo");
      scene.configureBasePlate(0, 0, 5);
      scene.showBasePlate();
      scene.idle(10);

      scene.world().showSection(util.select().position(HEARTH), Direction.DOWN);
      scene.idle(15);
      scene.overlay().showText(70)
         .text("La fragua es donde el lingote se pone al rojo antes de llevarlo al yunque")
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(80);

      scene.overlay().showText(70)
         .text("Fría no sirve de nada: necesita lava justo debajo, siempre")
         .colored(PonderPalette.RED)
         .placeNearTarget()
         .pointAt(util.vector().centerOf(LAVA))
         .attachKeyFrame();
      scene.idle(20);
      scene.world().showSection(util.select().position(LAVA), Direction.UP);
      scene.idle(70);

      scene.world().createItemEntity(util.vector().topOf(HEARTH).add(0, 0.5, 0), Vec3.ZERO,
         new ItemStack(Items.IRON_INGOT));
      scene.idle(20);
      scene.overlay().showText(80)
         .text("Échale el lingote y espera: saldrá al rojo, y así aguanta unos cuantos martillazos")
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(90);

      scene.overlay().showText(80)
         .text("Con la lava sola llega para el hierro y el oro. Para el diamante y la netherita hace falta chimenea")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(90);
      scene.markAsFinished();
   }

   /** Segunda escena: la chimenea, fila a fila, hasta la altura que pone la netherita al rojo. */
   public static void chimney(SceneBuilder scene, SceneBuildingUtil util) {
      scene.title("fragua_chimenea", "La chimenea de la fragua");
      scene.configureBasePlate(0, 0, 5);
      scene.showBasePlate();
      scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.DOWN);
      scene.idle(20);

      scene.overlay().showText(80)
         .text("Encima de la fragua se levanta una columna hueca de ladrillos")
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(90);

      // La fila de la propia fragua: ladrillos a los lados y detras, el frente libre.
      scene.world().showSection(util.select().layer(2), Direction.DOWN);
      scene.idle(20);
      scene.overlay().showText(80)
         .text("En la fila de la fragua van a los lados y detrás. El frente se deja libre, que es por donde se usa")
         .colored(PonderPalette.BLUE)
         .placeNearTarget()
         .pointAt(util.vector().blockSurface(HEARTH, Direction.NORTH))
         .attachKeyFrame();
      scene.idle(90);

      // Y de ahi para arriba, anillos completos.
      for (int y = 3; y < 3 + Chimney.HIGH_HEIGHT - 1; y++) {
         scene.world().showSection(util.select().layer(y), Direction.DOWN);
         scene.idle(12);
      }

      scene.overlay().showText(80)
         .text("A tres filas de alto, contando la de la fragua, ya pone el diamante al rojo")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().centerOf(2, 4, 2))
         .attachKeyFrame();
      scene.idle(90);

      for (int y = 3 + Chimney.HIGH_HEIGHT - 1; y < 3 + Chimney.MAX_HEIGHT - 1; y++) {
         scene.world().showSection(util.select().layer(y), Direction.DOWN);
         scene.idle(12);
      }

      scene.overlay().showText(90)
         .text("A seis, lo máximo: es lo único que pone al rojo la netherita para reforjar")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().centerOf(2, 3, 2))
         .attachKeyFrame();
      scene.idle(100);

      scene.overlay().showText(80)
         .text("Más alta no calienta más. Y el hueco del medio tiene que quedar vacío")
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(90);
      scene.markAsFinished();
   }

   private HearthScenes() {
   }
}
