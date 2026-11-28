package com.forja.compat.ponder;

import com.forja.registry.ForjaComponents;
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
 * El yunque: el recorrido de un lingote hasta ser la cabeza de un arma, y de qué depende que salga buena.
 *
 * <p>Escenario {@code yunque.nbt}: la fragua con su lava a la izquierda y el yunque a la derecha, que es
 * el camino que hace el jugador.
 */
public final class AnvilScenes {
   private static final BlockPos HEARTH = new BlockPos(1, 2, 2);
   private static final BlockPos ANVIL = new BlockPos(3, 2, 2);

   public static void forging(SceneBuilder scene, SceneBuildingUtil util) {
      scene.title("yunque", "Forjar un arma");
      scene.configureBasePlate(0, 0, 5);
      scene.showBasePlate();
      scene.idle(10);

      scene.world().showSection(util.select().position(ANVIL), Direction.DOWN);
      scene.idle(15);
      scene.overlay().showText(80)
         .text("Las armas no se hacen en la mesa: su cabeza se forja aquí, a martillazos")
         .placeNearTarget()
         .pointAt(util.vector().topOf(ANVIL))
         .attachKeyFrame();
      scene.idle(90);

      scene.world().showSection(util.select().fromTo(1, 1, 2, 1, 2, 2), Direction.DOWN);
      scene.idle(15);
      scene.world().createItemEntity(util.vector().topOf(HEARTH).add(0, 0.5, 0), Vec3.ZERO,
         new ItemStack(Items.IRON_INGOT));
      scene.idle(20);
      scene.overlay().showText(80)
         .text("Primero el lingote pasa por la fragua, que lo pone al rojo. Frío, el yunque no lo admite")
         .colored(PonderPalette.BLUE)
         .placeNearTarget()
         .pointAt(util.vector().topOf(HEARTH))
         .attachKeyFrame();
      scene.idle(90);

      ItemStack hot = new ItemStack(Items.IRON_INGOT);
      hot.set(ForjaComponents.HEAT.get(), com.forja.block.HearthBlockEntity.CHARGES_MAX);
      scene.world().createItemEntity(util.vector().topOf(ANVIL).add(0, 0.5, 0), Vec3.ZERO, hot);
      scene.idle(20);
      scene.overlay().showText(90)
         .text("Al rojo y en el yunque, se elige qué arma se quiere y se empieza a golpear")
         .placeNearTarget()
         .pointAt(util.vector().topOf(ANVIL))
         .attachKeyFrame();
      scene.idle(100);

      scene.world().createItemEntity(util.vector().topOf(ANVIL).add(0, 1.0, 0), new Vec3(0, -0.2, 0),
         new ItemStack(ForjaItems.HAMMER.get()));
      scene.idle(20);
      scene.overlay().showText(90)
         .text("Cada golpe mueve la aguja. Hay que dejarla justo en la marca, y cumplir las reglas de los últimos golpes")
         .placeNearTarget()
         .pointAt(util.vector().topOf(ANVIL))
         .attachKeyFrame();
      scene.idle(100);

      ItemStack head = new ItemStack(ForjaItems.head(com.forja.metal.HeadType.values()[0]));
      head.set(ForjaComponents.METAL.get(), com.forja.metal.ForgeMetal.IRON.key());
      scene.world().createItemEntity(util.vector().topOf(ANVIL).add(0, 0.5, 0), Vec3.ZERO, head);
      scene.idle(20);
      scene.overlay().showText(100)
         .text("Cuantos menos golpes de más des, mejor sale: de muy mala a excepcional según lo limpio que forjes")
         .colored(PonderPalette.OUTPUT)
         .placeNearTarget()
         .pointAt(util.vector().topOf(ANVIL))
         .attachKeyFrame();
      scene.idle(110);

      scene.overlay().showText(90)
         .text("La cabeza sola no es un arma: con un asta en la mesa se monta, y ahí ya sale el arma entera")
         .placeNearTarget()
         .pointAt(util.vector().topOf(ANVIL))
         .attachKeyFrame();
      scene.idle(100);
      scene.markAsFinished();
   }

   private AnvilScenes() {
   }
}
