package com.forja.net;

import com.forja.Forja;
import com.forja.block.AnvilBlockEntity;
import com.forja.forge.ForgeStep;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Los dos únicos botones que el cliente puede pulsar: dar un golpe y cambiar de plan. */
public final class AnvilPayloads {

   /** «He pulsado este golpe». */
   public record Step(BlockPos pos, int step) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Step> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "golpe"));

      public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, Step> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC, Step::pos,
         ByteBufCodecs.VAR_INT, Step::step,
         Step::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** «Pásame al plan siguiente o al anterior». */
   public record Plan(BlockPos pos, int delta) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Plan> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "plan"));

      public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, Plan> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC, Plan::pos,
         ByteBufCodecs.VAR_INT, Plan::delta,
         Plan::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** «Enséñame lo que puedo forjar con esta pieza». */
   public record RequestPlans(BlockPos pos) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<RequestPlans> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "pedir_planes"));

      public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, RequestPlans> CODEC =
         BlockPos.STREAM_CODEC.map(RequestPlans::new, RequestPlans::pos).cast();

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** La respuesta: lo que sale de cada plan, en orden, y cuál está elegido. */
   public record PlanList(BlockPos pos, java.util.List<net.minecraft.world.item.ItemStack> results, int selected)
      implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<PlanList> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "planes"));

      public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PlanList> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC, PlanList::pos,
         net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), PlanList::results,
         ByteBufCodecs.VAR_INT, PlanList::selected,
         PlanList::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** «Quiero este plan». */
   public record SelectPlan(BlockPos pos, int index) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<SelectPlan> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "elegir_plan"));

      public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, SelectPlan> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC, SelectPlan::pos,
         ByteBufCodecs.VAR_INT, SelectPlan::index,
         SelectPlan::new
      );

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** «Suelda los dos lingotes». */
   public record Weld(BlockPos pos) implements CustomPacketPayload {
      public static final CustomPacketPayload.Type<Weld> TYPE =
         new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "soldar"));

      public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, Weld> CODEC =
         BlockPos.STREAM_CODEC.map(Weld::new, Weld::pos).cast();

      @Override
      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static void handleWeld(Weld payload, IPayloadContext context) {
      context.enqueueWork(() -> anvil(payload.pos(), context).ifPresent(anvil -> anvil.weld(context.player())));
   }

   public static void handleRequestPlans(RequestPlans payload, IPayloadContext context) {
      context.enqueueWork(() -> anvil(payload.pos(), context).ifPresent(anvil -> {
         // Al abrir la lista es cuando el jugador está buscando la receta: si la de joyería no está, aquí es
         // donde hay que decirle por qué.
         anvil.explainJewel(context.player());
         // Una joya se enseña como lo que va a salir: si esa gema la termina, la joya de verdad.
         var registries = context.player().level().registryAccess();
         java.util.List<net.minecraft.world.item.ItemStack> results = anvil.plans(context.player()).stream()
            .map(plan -> plan.kind() == com.forja.plan.ForgePlans.Kind.JEWEL
               ? com.forja.compat.jewel.Jewelry.preview(registries, plan.result(), plan.gem())
               : plan.result())
            .toList();
         context.reply(new PlanList(payload.pos(), results, anvil.planIndex()));
      }));
   }

   public static void handleSelectPlan(SelectPlan payload, IPayloadContext context) {
      context.enqueueWork(() -> anvil(payload.pos(), context).ifPresent(anvil -> anvil.selectPlan(payload.index(), context.player())));
   }

   public static void handleStep(Step payload, IPayloadContext context) {
      context.enqueueWork(() -> anvil(payload.pos(), context).ifPresent(anvil -> {
         if (payload.step() >= 0 && payload.step() < ForgeStep.VALUES.length) {
            anvil.hit(context.player(), ForgeStep.VALUES[payload.step()]);
         }
      }));
   }

   public static void handlePlan(Plan payload, IPayloadContext context) {
      context.enqueueWork(() -> anvil(payload.pos(), context).ifPresent(anvil -> anvil.cyclePlan(payload.delta(), context.player())));
   }

   /**
    * El yunque del que habla el paquete, si el jugador lo tiene a mano.
    *
    * <p>La comprobación de distancia no sobra: el cliente manda la posición, y un cliente puede
    * mandar cualquier cosa.
    */
   private static java.util.Optional<AnvilBlockEntity> anvil(BlockPos pos, IPayloadContext context) {
      if (!(context.player() instanceof ServerPlayer player)) {
         return java.util.Optional.empty();
      }

      if (player.distanceToSqr(pos.getCenter()) > 64.0) {
         return java.util.Optional.empty();
      }

      return player.level().getBlockEntity(pos) instanceof AnvilBlockEntity anvil
         ? java.util.Optional.of(anvil)
         : java.util.Optional.empty();
   }

   private AnvilPayloads() {
   }
}
