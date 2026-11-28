package com.forja.plan;

import com.forja.forge.ForgeRule;
import com.forja.item.HeadItem;
import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Qué se puede forjar con lo que hay en el yunque.
 *
 * <p>No hay planes escritos: salen de la pieza. Un lingote al rojo ofrece todas las cabezas de un
 * lingote de su metal cuya arma exista en el pack; uno doble, las de dos. Y una pieza de diamante con
 * un lingote de netherita al lado ofrece reforzarla.
 */
public final class ForgePlans {

   /** Lo que hace un plan al terminarse. */
   public enum Kind {
      /** Convierte el lingote en una cabeza. El calor lo pone el lingote del hueco principal. */
      HEAD,
      /** Refuerza con netherita un arma de diamante. El calor lo pone el lingote del segundo hueco. */
      REINFORCE,
      /** Engarza una gema en una joya. El calor lo pone la pieza del hueco principal. */
      JEWEL
   }

   /**
    * Un plan: qué sale, con qué reglas, y de dónde sale el objetivo.
    *
    * @param result lo que queda en el yunque al terminar, todavía sin la calidad puesta
    */
   public record Plan(Kind kind, ItemStack result, List<ForgeRule> rules, String gem) {
      public Plan(Kind kind, ItemStack result, List<ForgeRule> rules) {
         this(kind, result, rules, null);
      }

      /**
       * Dónde tiene que quedar la barra en este mundo: entre 40 y 113, sacado de la semilla y de lo que
       * se forja, como en TerraFirmaCraft. Igual en todo el servidor, distinto en cada mundo.
       */
      public int target(long seed) {
         String metal = this.result.getOrDefault(ForjaComponents.METAL.get(), "");
         // La gema entra en la cuenta para que cada engarce de una misma joya pida un objetivo distinto:
         // si no, las tres piedras de un amuleto se forjarían tres veces igual y sería un solo trabajo.
         String what = BuiltInRegistries.ITEM.getKey(this.result.getItem()) + "/" + metal
            + (this.gem == null ? "" : "/" + this.gem) + jewelStep();
         long hash = seed * 31 + what.hashCode();
         return 40 + (int)Math.floorMod(new java.util.Random(hash).nextLong(), 74L);
      }

      /** Qué engarce es éste, para que el objetivo cambie de uno a otro. */
      private String jewelStep() {
         com.forja.jewel.JewelProgress work = this.result.get(ForjaComponents.JEWEL.get());
         return work == null ? "" : "/" + work.filled();
      }
   }

   /** Los planes que admite lo que hay en el yunque, sin contar los que dependen de quién lo usa. */
   public static List<Plan> forAnvil(ItemStack main, ItemStack second) {
      return forAnvil(main, second, null);
   }

   /**
    * Los planes que admite lo que hay en el yunque, en orden.
    *
    * <p>El jugador hace falta para la joyería y solo para ella: los patrones que se sabe son suyos, no del
    * yunque. Con {@code null} salen los demás planes igual.
    *
    * <p>Con algo arriba solo salen los planes que juntan las dos cosas: un lingote de netherita con unas
    * botas de diamante ofrece las botas de netherita y nada más. Las cabezas de arma son solo del lingote, así
    * que piden el hueco de arriba vacío.
    */
   public static List<Plan> forAnvil(ItemStack main, ItemStack second, net.minecraft.world.entity.player.Player player) {
      List<Plan> plans = new ArrayList<>();

      Piece.of(main).filter(piece -> second.isEmpty() && piece.metal().makesHeads()).ifPresent(piece -> {
         for (HeadType type : HeadType.values()) {
            if (type.ingots() == piece.ingots() && type.weapon(piece.metal()).isPresent()) {
               ItemStack head = new ItemStack(ForjaItems.head(type));
               head.set(ForjaComponents.METAL.get(), piece.metal().key());
               plans.add(new Plan(Kind.HEAD, head, type.form().rules()));
            }
         }
      });

      reinforcement(main, second).ifPresent(plans::add);
      plans.addAll(jewellery(main, second, player));
      return plans;
   }

   /**
    * Engarzar: una gema en el segundo hueco y, en el principal, o un lingote al rojo con el que empezar la
    * pieza, o una pieza a medias esperando la siguiente piedra.
    *
    * <p>Sale un plan por cada patrón que el jugador se sepa que admita ese metal y esa gema, así que el
    * mismo rubí en el mismo lingote de oro puede ser un anillo de engarce o un amuleto sencillo, y eso se
    * elige en la lista del yunque.
    */
   private static List<Plan> jewellery(ItemStack main, ItemStack second, net.minecraft.world.entity.player.Player player) {
      if (player == null || second.isEmpty() || !com.forja.compat.jewel.Jewelry.present()) {
         return List.of();
      }

      com.forja.jewel.JewelProgress started = main.get(ForjaComponents.JEWEL.get());
      if (started != null) {
         return nextSocket(started, second, player);
      }

      return Piece.of(main)
         .map(piece -> firstSocket(piece, second, player))
         .orElse(List.of());
   }

   /** El primer engarce: elige patrón y metal, y de ahí sale la pieza a medias. */
   private static List<Plan> firstSocket(
      Piece piece, ItemStack gem, net.minecraft.world.entity.player.Player player
   ) {
      var registries = player.level().registryAccess();
      List<Plan> plans = new ArrayList<>();
      for (com.forja.jewel.JewelSpec spec : com.forja.compat.jewel.Jewelry.known(player)) {
         if (!spec.allows(piece.metal().key())) {
            continue;
         }

         var pattern = com.forja.compat.jewel.Jewelry.pattern(registries, spec.pattern());
         if (pattern.isEmpty()) {
            continue;
         }

         var material = com.forja.compat.jewel.Jewelry.gemFor(registries, pattern.get(), 0, gem);
         if (material.isEmpty()) {
            continue;
         }

         ItemStack blank = com.forja.item.JewelBlankItem.of(
            ForjaItems.JEWEL_BLANK.get(), spec.pattern(), piece.metal().key());
         plans.add(new Plan(Kind.JEWEL, blank, spec.form(0).rules(),
            com.forja.compat.jewel.Jewelry.idOf(material.get())));
      }

      return plans;
   }

   /** Los siguientes: el patrón ya está decidido, así que solo hay un plan. */
   private static List<Plan> nextSocket(
      com.forja.jewel.JewelProgress work, ItemStack gem, net.minecraft.world.entity.player.Player player
   ) {
      var registries = player.level().registryAccess();
      var pattern = com.forja.compat.jewel.Jewelry.pattern(registries, work.pattern());
      if (pattern.isEmpty()) {
         return List.of();
      }

      var spec = com.forja.compat.jewel.Jewelry.spec(pattern.get());
      if (spec.isEmpty() || work.complete(spec.get().sockets())) {
         return List.of();
      }

      var material = com.forja.compat.jewel.Jewelry.gemFor(registries, pattern.get(), work.filled(), gem);
      if (material.isEmpty()) {
         return List.of();
      }

      ItemStack blank = com.forja.item.JewelBlankItem.of(
         ForjaItems.JEWEL_BLANK.get(), work.pattern(), work.metal());
      blank.set(ForjaComponents.JEWEL.get(), work);
      return List.of(new Plan(Kind.JEWEL, blank, spec.get().form(work.filled()).rules(),
         com.forja.compat.jewel.Jewelry.idOf(material.get())));
   }

   /**
    * Reforzar a netherita: el lingote de netherita abajo y la pieza de diamante arriba —arma, armadura o
    * herramienta, de donde sea—.
    *
    * <p>Ese reparto es el de todo el yunque: **abajo el metal al rojo, que es el que lleva el calor y el
    * trabajo, y arriba lo que se le junta.** Vale para las tres cosas que hace: el segundo lingote que se
    * suelda, la pieza que se refuerza y la gema que se engarza.
    */
   private static Optional<Plan> reinforcement(ItemStack ingot, ItemStack piece) {
      if (piece.isEmpty() || !ForgeMetal.NETHERITE.isIngot(ingot)) {
         return Optional.empty();
      }

      return com.forja.metal.Reinforcement.netheriteOf(piece.getItem()).map(netherite -> {
         // Como la mesa de herrería: la pieza nueva conserva todo lo que llevaba, encantamientos incluidos.
         ItemStack reinforced = piece.transmuteCopy(netherite, 1);
         reinforced.remove(ForjaComponents.WORK.get());
         return new Plan(Kind.REINFORCE, reinforced, com.forja.metal.Reinforcement.rulesFor(piece.getItem()));
      });
   }

   /** El metal de una cabeza, para saber qué arma monta. */
   public static Optional<ForgeMetal> headMetal(ItemStack head) {
      return head.getItem() instanceof HeadItem ? HeadItem.metal(head) : Optional.empty();
   }

   /**
    * Si esta pila se puede meter en la fragua: un lingote, un lingote doble, o una joya a medio engarzar,
    * que hay que recalentar entre piedra y piedra.
    */
   public static boolean heatable(ItemStack stack) {
      return Piece.of(stack).isPresent() || stack.has(ForjaComponents.JEWEL.get());
   }

   /**
    * Si esta pila es una gema de joyería.
    *
    * <p>Devuelve falso sin el mod puesto, así que sin joyería los huecos se comportan como siempre.
    */
   public static boolean isGem(net.minecraft.world.entity.player.Player player, ItemStack stack) {
      return player != null && com.forja.compat.jewel.Jewelry.present()
         && com.forja.compat.jewel.Jewelry.isGem(player.level().registryAccess(), stack);
   }

   /** Lo que va en el hueco de abajo: el metal que se trabaja y que lleva el calor. */
   public static boolean workable(ItemStack stack) {
      return Piece.of(stack).isPresent() || stack.has(ForjaComponents.JEWEL.get());
   }

   /**
    * Lo que va en el hueco de arriba: lo que se le junta a la pieza de abajo.
    *
    * <p>Un lingote —para soldar—, una pieza de diamante que se pueda reforzar, o una gema. Nada más, para que
    * no haya forma de poner las cosas al revés y quedarse sin recetas sin saber por qué.
    */
   public static boolean joinable(net.minecraft.world.entity.player.Player player, ItemStack stack) {
      return Piece.of(stack).isPresent()
         || com.forja.metal.Reinforcement.netheriteOf(stack.getItem()).isPresent()
         || isGem(player, stack);
   }

   /** El arma que monta una cabeza, si existe en el pack. */
   public static Optional<Item> weaponOf(ItemStack head) {
      return head.getItem() instanceof HeadItem item
         ? HeadItem.metal(head).flatMap(metal -> item.type().weapon(metal))
         : Optional.empty();
   }

   private ForgePlans() {
   }
}
