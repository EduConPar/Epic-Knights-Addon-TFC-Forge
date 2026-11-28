package com.forja.registry;

import com.forja.Forja;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Lo que este mod le cuelga a un objeto. */
public final class ForjaComponents {
   public static final DeferredRegister<DataComponentType<?>> REGISTRY =
      DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Forja.MOD_ID);

   /** La calidad con la que se forjó, por su clave: {@code common}, {@code exceptional}… */
   public static final Supplier<DataComponentType<String>> QUALITY = REGISTRY.register(
      "calidad",
      () -> DataComponentType.<String>builder()
         .persistent(Codec.STRING)
         .networkSynchronized(ByteBufCodecs.STRING_UTF8)
         .build()
   );

   /**
    * Golpes que le quedan a la pieza antes de enfriarse.
    *
    * <p>Lo ponen la fragua y el molde recién roto. Una pieza sin él está fría.
    */
   public static final Supplier<DataComponentType<Integer>> HEAT = REGISTRY.register(
      "calor",
      () -> DataComponentType.<Integer>builder()
         .persistent(Codec.INT)
         .networkSynchronized(ByteBufCodecs.VAR_INT)
         .build()
   );

   /** El metal de una cabeza de arma: {@code iron}, {@code gold}, {@code diamond}… */
   public static final Supplier<DataComponentType<String>> METAL = REGISTRY.register(
      "metal",
      () -> DataComponentType.<String>builder()
         .persistent(Codec.STRING)
         .networkSynchronized(ByteBufCodecs.STRING_UTF8)
         .build()
   );

   /** La cabeza que describe un plano de forja. */
   public static final Supplier<DataComponentType<String>> PLAN = REGISTRY.register(
      "plano",
      () -> DataComponentType.<String>builder()
         .persistent(Codec.STRING)
         .networkSynchronized(ByteBufCodecs.STRING_UTF8)
         .build()
   );

   /**
    * Por dónde va una pieza en el yunque: la barra, los golpes dados, los tres últimos y el plan.
    *
    * <p>Vive en la pieza y no en el yunque, como en TerraFirmaCraft, para que al sacarla a recalentar
    * no se pierda nada: se vuelve a poner y sigue donde estaba.
    */
   public static final Supplier<DataComponentType<Work>> WORK = REGISTRY.register(
      "trabajo",
      () -> DataComponentType.<Work>builder()
         .persistent(Work.CODEC)
         .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodec(Work.CODEC))
         .build()
   );

   private static final Codec<com.forja.jewel.JewelProgress> JEWEL_CODEC =
      com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
         Codec.STRING.fieldOf("patron").forGetter(com.forja.jewel.JewelProgress::pattern),
         Codec.STRING.fieldOf("metal").forGetter(com.forja.jewel.JewelProgress::metal),
         Codec.STRING.listOf().fieldOf("gemas").forGetter(com.forja.jewel.JewelProgress::gems),
         Codec.STRING.listOf().fieldOf("calidades").forGetter(com.forja.jewel.JewelProgress::qualities)
      ).apply(instance, com.forja.jewel.JewelProgress::new));

   /**
    * La joya a medio engarzar: el patrón, el metal del aro y las gemas que ya lleva con su calidad.
    *
    * <p>Vive en la pieza como {@link #WORK}, así que se puede sacar del yunque a recalentar entre gema y
    * gema sin perder lo hecho.
    */
   public static final Supplier<DataComponentType<com.forja.jewel.JewelProgress>> JEWEL = REGISTRY.register(
      "joya",
      () -> DataComponentType.<com.forja.jewel.JewelProgress>builder()
         .persistent(JEWEL_CODEC)
         .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodec(JEWEL_CODEC))
         .build()
   );

   /** El trabajo tal y como se guarda en la pieza. */
   public record Work(int work, int taken, java.util.List<String> history, int plan) {
      public static final Codec<Work> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
         Codec.INT.fieldOf("barra").forGetter(Work::work),
         Codec.INT.fieldOf("golpes").forGetter(Work::taken),
         Codec.STRING.listOf().fieldOf("ultimos").forGetter(Work::history),
         Codec.INT.optionalFieldOf("plan", 0).forGetter(Work::plan)
      ).apply(instance, Work::new));

      public static Work of(com.forja.forge.ForgeWork work, int plan) {
         var history = work.history();
         java.util.List<String> steps = new java.util.ArrayList<>(3);
         for (var step : new com.forja.forge.ForgeStep[] { history.last(), history.secondLast(), history.thirdLast() }) {
            steps.add(step == null ? "" : step.key());
         }

         return new Work(work.work(), work.taken(), steps, plan);
      }

      public com.forja.forge.ForgeWork toWork() {
         return new com.forja.forge.ForgeWork(this.work, new com.forja.forge.ForgeHistory(
            step(0), step(1), step(2)
         ), this.taken);
      }

      private com.forja.forge.ForgeStep step(int index) {
         return index < this.history.size() ? com.forja.forge.ForgeStep.of(this.history.get(index)).orElse(null) : null;
      }
   }

   private ForjaComponents() {
   }
}
