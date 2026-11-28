package com.forja.client;

import com.forja.Forja;
import com.forja.compat.HeatSources;
import com.forja.compat.OiledBurner;
import dev.engine_room.flywheel.lib.instance.ColoredLitInstance;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * El blaze negro de un quemador aceitado.
 *
 * <p>No se tiñe nada: se le cambia el modelo por uno nuestro, con su propia textura ennegrecida (ver
 * {@link BlackBlazeSprites}). Create decide qué blaze dibujar en un solo sitio —{@code getBlazeModel}—,
 * y por ahí pasan sus dos motores de dibujo, el de Flywheel y el de siempre. Así que basta con avisar
 * justo antes de quién se va a dibujar, y devolver el nuestro cuando toca.
 */
public final class BlackBlaze {
   /** Hollín con un punto de morado, para teñir lo que rodea al blaze. */
   public static final int SOOT = 0x2B1E33;

   private static final int WHITE = 0xFFFFFF;

   private static PartialModel black;
   private static PartialModel blackActive;

   /** Si el quemador que se está dibujando ahora mismo arde en negro. Lo pone quien sabe su posición. */
   private static boolean next;

   /** El campo donde Flywheel guarda el quemador; se busca una vez y se recuerda. */
   private static java.lang.reflect.Field burnerField;
   private static boolean broken;

   /** Crea los modelos. Solo se llama si Create está puesto, que si no estos tipos no existen. */
   public static void register() {
      black = PartialModel.of(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "block/black_blaze"));
      blackActive = PartialModel.of(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "block/black_blaze_active"));
   }

   /** Lo mismo, preguntándoselo a un quemador concreto: vale también en una escena de ponder. */
   public static boolean burningBlack(net.minecraft.world.level.block.entity.BlockEntity burner) {
      return burner != null && burningBlack(burner.getLevel(), burner.getBlockPos());
   }

   /**
    * Si el quemador de esta posición arde en negro ahora mismo.
    *
    * <p>No basta con que le hayan echado aceite: el aceite no calienta por su cuenta, aviva un fuego que
    * ya está al máximo. Si el pastel de blaze se apaga —y dura menos que el aceite—, el quemador deja de
    * dar obra maestra, así que tampoco debe verse negro. El nivel de fuego va en el blockstate, que el
    * cliente ya tiene, así que se puede mirar aquí mismo.

    * <p>El mundo llega de fuera y no se coge el del jugador a propósito: en una escena de ponder el
    * quemador vive en un mundo aparte, y preguntando por el del jugador nunca saldría negro.
    */
   public static boolean burningBlack(net.minecraft.world.level.Level level, BlockPos pos) {
      if (level == null) {
         return false;
      }

      // En el mundo de verdad el aceite llega por su paquete; en una escena de ponder lo lleva puesto la
      // propia entidad de bloque, que allí sí se puede tocar a mano.
      if (!OiledBurners.isOiled(pos) && !OiledBurner.isOiled(level, pos)) {
         return false;
      }

      return HeatSources.of(level.getBlockState(pos)) >= HeatSources.MAX;
   }

   /**
    * El quemador que dibuja este visual de Flywheel.
    *
    * <p>Va por reflexión y no por mixin porque el campo lo declara una clase de más arriba de Flywheel,
    * y mixin solo sabe alcanzar los de la clase misma. Se busca una vez y se guarda.
    */
   public static net.minecraft.world.level.block.entity.BlockEntity burnerOf(Object visual) {
      if (broken) {
         return null;
      }

      try {
         if (burnerField == null) {
            for (Class<?> c = visual.getClass(); c != null && burnerField == null; c = c.getSuperclass()) {
               for (var field : c.getDeclaredFields()) {
                  if ("blockEntity".equals(field.getName())) {
                     field.setAccessible(true);
                     burnerField = field;
                     break;
                  }
               }
            }
         }

         return burnerField == null ? null
            : (net.minecraft.world.level.block.entity.BlockEntity) burnerField.get(visual);
      } catch (ReflectiveOperationException | RuntimeException e) {
         broken = true;
         Forja.LOGGER.warn("No se encuentra el quemador que dibuja Flywheel; no habrá blaze negro", e);
         return null;
      }
   }

   /** Avisa de cómo arde el quemador que Create está a punto de dibujar. */
   public static void mark(boolean burningBlack) {
      next = burningBlack;
   }

   /**
    * Tiñe de hollín una pieza del quemador —las varas, la llama— o la devuelve a su color.
    *
    * <p>La cabeza del blaze no pasa por aquí: esa lleva modelo y textura propios. Esto es para lo que
    * rodea, que si no quedaría un bicho negro dentro de una hoguera naranja.
    *
    * <p>Solo se escribe cuando de verdad cambia: esto corre en cada cuadro y cada escritura obliga a
    * subir la instancia a la tarjeta gráfica.
    */
   public static void tint(ColoredLitInstance piece, boolean burningBlack) {
      if (piece == null) {
         return;
      }

      int color = burningBlack ? SOOT : WHITE;
      byte r = (byte) (color >> 16);
      byte g = (byte) (color >> 8);
      byte b = (byte) color;
      if (piece.red == r && piece.green == g && piece.blue == b) {
         return;
      }

      piece.red = r;
      piece.green = g;
      piece.blue = b;
      piece.setChanged();
   }

   /** El modelo que hay que dibujar, o vacío si este quemador no lleva aceite. */
   public static PartialModel take(boolean active) {
      if (!next) {
         return null;
      }

      next = false;
      return active ? blackActive : black;
   }

   private BlackBlaze() {
   }
}
