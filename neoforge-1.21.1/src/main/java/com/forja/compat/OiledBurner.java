package com.forja.compat;

import com.forja.Forja;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Quemadores de Create avivados con aceite de forja.
 *
 * <p>Create solo tiene tres combustibles —ninguno, normal y el pastel de blaze—, así que el escalón de
 * más no cabe en su enumeración. Se lleva aquí: el quemador guarda hasta cuándo está aceitado, y con eso
 * la basin de encima sabe que lo que salga es obra maestra.
 *
 * <p>Se guarda como un dato pegado a su entidad de bloque, sin tocar la suya: si se desinstala este mod,
 * el quemador sigue siendo un quemador normal.
 */
public final class OiledBurner {
   /** Lo que dura el aceite: cinco minutos de reloj. */
   public static final int DURATION = 6000;

   public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
      DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Forja.MOD_ID);

   /** Hasta qué tick del mundo sigue aceitado. */
   public static final Supplier<AttachmentType<Long>> OILED_UNTIL = ATTACHMENTS.register(
      "aceitado_hasta", () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).build()
   );

   private static final String BURNER = "blaze_burner";

   /** Si este bloque es un quemador de Create. */
   public static boolean isBurner(BlockState state) {
      var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      return "create".equals(id.getNamespace()) && id.getPath().endsWith(BURNER);
   }

   /** Marca el quemador como aceitado desde ahora. */
   public static void oil(BlockEntity burner) {
      if (burner.getLevel() != null) {
         long until = burner.getLevel().getGameTime() + DURATION;
         burner.setData(OILED_UNTIL.get(), until);
         burner.setChanged();
         com.forja.net.BurnerPayloads.announce(burner, until);
      }
   }

   /** Si el quemador de esta posición sigue aceitado. */
   public static boolean isOiled(BlockGetter level, BlockPos pos) {
      BlockEntity burner = level.getBlockEntity(pos);
      if (burner == null || !(level instanceof Level world)) {
         return false;
      }

      return burner.getExistingData(OILED_UNTIL.get()).orElse(0L) > world.getGameTime();
   }

   private OiledBurner() {
   }
}
