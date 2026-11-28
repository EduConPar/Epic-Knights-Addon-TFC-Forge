package com.forja.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Los quemadores que este cliente sabe que están aceitados, para pintarles el blaze de negro. */
public final class OiledBurners {
   private static final Map<BlockPos, Long> HASTA = new HashMap<>();

   public static void set(BlockPos pos, long until) {
      HASTA.put(pos.immutable(), until);
   }

   /** Si el quemador de esta posición sigue aceitado ahora mismo. */
   public static boolean isOiled(BlockPos pos) {
      Long until = HASTA.get(pos);
      if (until == null) {
         return false;
      }

      var level = Minecraft.getInstance().level;
      if (level == null || level.getGameTime() >= until) {
         HASTA.remove(pos);
         return false;
      }

      return true;
   }

   /** Al cambiar de mundo o de dimensión: las posiciones de antes ya no valen. */
   public static void clear() {
      HASTA.clear();
   }

   private OiledBurners() {
   }
}
