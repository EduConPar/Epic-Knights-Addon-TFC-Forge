package com.forja.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Niveles de calor, y el que da el bloque que haya debajo de algo.
 *
 * <p>La fragua ya no lo usa —su calor sale de la lava y de su chimenea, ver {@code forge.Chimney}—; queda
 * para la línea de Create, donde la calidad dependerá del calor del quemador bajo la basin.
 *
 * <p>Create entra por aquí sin que este mod compile contra él. Su quemador guarda el nivel de fuego
 * en el propio blockstate, así que basta con mirar el nombre del bloque y el valor de su propiedad
 * {@code blaze}: si Create no está, nadie pregunta y no pasa nada.
 */
public final class HeatSources {
   /** No calienta. */
   public static final int NONE = 0;
   /** Fuego flojo: hoguera o magma. */
   public static final int LOW = 1;
   /** Al rojo: lava, fuego o el quemador de Create encendido. */
   public static final int HIGH = 2;
   /** El máximo: el quemador de Create en superheated. */
   public static final int MAX = 3;

   private static final String CREATE = "create";
   /** Create llama «blaze» a esa propiedad; en versiones viejas se llamaba «heat_level». */
   private static final java.util.Set<String> HEAT_LEVEL = java.util.Set.of("blaze", "heat_level");

   /** El calor que le llega a un bloque desde el de debajo. */
   public static int below(Level level, BlockPos pos) {
      return of(level.getBlockState(pos.below()));
   }

   /** El calor que da un bloque. */
   public static int of(BlockState state) {
      if (state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
         return HIGH;
      }

      if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.MAGMA_BLOCK)) {
         return LOW;
      }

      var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      if (CREATE.equals(id.getNamespace())) {
         return createHeat(state);
      }

      return NONE;
   }

   /** El nivel del quemador de Create, leído de su blockstate por el nombre de la propiedad. */
   private static int createHeat(BlockState state) {
      for (Property<?> property : state.getProperties()) {
         if (HEAT_LEVEL.contains(property.getName())) {
            return levelOf(state.getValue(property).toString());
         }
      }

      return NONE;
   }

   /**
    * Lo que vale cada nivel del quemador de Create.
    *
    * <p>Está aparte y recibe texto a propósito: así se puede probar sin Create delante y sin
    * Minecraft delante.
    */
   public static int levelOf(String heatLevel) {
      if (heatLevel == null) {
         return NONE;
      }

      return switch (heatLevel.toLowerCase(java.util.Locale.ROOT)) {
         case "seething" -> MAX;
         case "kindled" -> HIGH;
         case "smouldering", "fading" -> LOW;
         default -> NONE;
      };
   }

   private HeatSources() {
   }
}
