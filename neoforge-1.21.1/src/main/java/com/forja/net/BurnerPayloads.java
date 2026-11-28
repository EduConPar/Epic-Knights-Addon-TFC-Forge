package com.forja.net;

import com.forja.Forja;
import com.forja.compat.OiledBurner;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lo único que el cliente necesita saber de un quemador ajeno: si está aceitado y hasta cuándo.
 *
 * <p>El aceite vive en un dato pegado a la entidad de bloque de Create, y esos datos no viajan solos.
 * Como el blaze hay que pintarlo de negro en la pantalla de cada jugador, va por su cuenta: se avisa al
 * aceitar, y se pone al día a quien reciba el trozo de mundo después.
 */
public final class BurnerPayloads {

   /** «Ese quemador está aceitado hasta este tick». */
   public record Oiled(BlockPos pos, long until) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Oiled> TYPE = new CustomPacketPayload.Type<>(
         ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "quemador_aceitado"));

      public static final StreamCodec<FriendlyByteBuf, Oiled> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC, Oiled::pos,
         ByteBufCodecs.VAR_LONG, Oiled::until,
         Oiled::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Avisa a los que están mirando ese trozo de mundo de que el quemador acaba de arder en negro. */
   public static void announce(BlockEntity burner, long until) {
      if (burner.getLevel() instanceof ServerLevel level) {
         PacketDistributor.sendToPlayersTrackingChunk(level, new net.minecraft.world.level.ChunkPos(burner.getBlockPos()),
            new Oiled(burner.getBlockPos(), until));
      }
   }

   /**
    * Al entregarle un trozo de mundo a alguien, contarle los quemadores aceitados que lleva dentro.
    *
    * <p>Si no, quien llega tarde —o vuelve de otra dimensión— vería el blaze normal hasta que se acabe
    * el aceite.
    */
   public static void catchUp(ChunkWatchEvent.Sent event) {
      long now = event.getLevel().getGameTime();
      for (BlockEntity burner : event.getChunk().getBlockEntities().values()) {
         if (!OiledBurner.isBurner(burner.getBlockState())) {
            continue;
         }

         long until = burner.getExistingData(OiledBurner.OILED_UNTIL.get()).orElse(0L);
         if (until > now) {
            PacketDistributor.sendToPlayer(event.getPlayer(), new Oiled(burner.getBlockPos(), until));
         }
      }
   }

   private BurnerPayloads() {
   }
}
