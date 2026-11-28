package com.forja.block;

import com.forja.forge.ForgeQuality;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import com.forja.forge.ForgeWork;
import com.forja.menu.AnvilMenu;
import com.forja.plan.ForgePlans;
import com.forja.plan.ForgePlans.Kind;
import com.forja.plan.ForgePlans.Plan;
import com.forja.plan.Piece;
import com.forja.registry.ForjaBlocks;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaItems;
import com.forja.registry.ForjaSounds;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * El yunque: dos huecos para piezas y uno para el martillo, como el de TerraFirmaCraft.
 *
 * <p>Con un lingote al rojo en el hueco principal se forja una cabeza. Con dos lingotes del mismo metal,
 * uno en cada hueco, se sueldan en uno doble. Y con un arma de diamante en el principal y un lingote de
 * netherita en el otro, se refuerza el arma.
 *
 * <p>Por dónde va el trabajo se guarda en la pieza del hueco principal ({@link ForjaComponents#WORK}),
 * no aquí, así que se puede sacar a recalentar sin perder nada. Las cuentas viven en
 * {@link com.forja.forge}.
 */
public class AnvilBlockEntity extends BlockEntity implements Container, MenuProvider {
   public static final int SLOT_INPUT = 0;
   public static final int SLOT_SECOND = 1;
   public static final int SLOT_HAMMER = 2;

   private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);

   /** La lista de planes del tick, que si no se recalcula una vez por dato de la pantalla. */
   private List<Plan> cachedPlans;
   private long cachedAt = -1L;
   private java.util.UUID cachedFor;

   public AnvilBlockEntity(BlockPos pos, BlockState state) {
      super(ForjaBlocks.ANVIL_ENTITY.get(), pos, state);
   }

   private ItemStack main() {
      return this.items.get(SLOT_INPUT);
   }

   private ItemStack second() {
      return this.items.get(SLOT_SECOND);
   }

   // --- Planes ----------------------------------------------------------------------------------

   public List<Plan> plans() {
      return plans(null);
   }

   /**
    * Los planes que hay ahora mismo. El jugador solo hace falta para la joyería: los patrones que se sabe
    * son suyos, así que dos jugadores ante el mismo yunque no ven la misma lista.
    */
   public List<Plan> plans(Player player) {
      // La pantalla lee sus quince datos uno a uno y cada tick, así que sin esto la lista se recalculaba
      // quince veces por tick; y calcularla recorre el registro de materiales por cada patrón conocido. Se
      // guarda por tick y por jugador, y cualquier cambio en los huecos la tira.
      long now = this.level == null ? 0L : this.level.getGameTime();
      java.util.UUID who = player == null ? null : player.getUUID();
      if (this.cachedPlans != null && this.cachedAt == now && java.util.Objects.equals(this.cachedFor, who)) {
         return this.cachedPlans;
      }

      this.cachedPlans = ForgePlans.forAnvil(main(), second(), player);
      this.cachedAt = now;
      this.cachedFor = who;
      return this.cachedPlans;
   }

   /** Tira la lista guardada: lo que había en los huecos ha cambiado. */
   private void forgetPlans() {
      this.cachedPlans = null;
   }

   /** El plan elegido, o {@code null} si lo que hay no admite ninguno. */
   public Plan plan() {
      return plan(null);
   }

   public Plan plan(Player player) {
      List<Plan> plans = plans(player);
      return plans.isEmpty() ? null : plans.get(Math.floorMod(planIndex(), plans.size()));
   }

   public int target() {
      return target(null);
   }

   public int target(Player player) {
      Plan plan = plan(player);
      return plan == null ? -1 : plan.target(seed());
   }

   private long seed() {
      return this.level instanceof ServerLevel server ? server.getSeed() : 0L;
   }

   public ForgeWork work() {
      ForjaComponents.Work stored = main().get(ForjaComponents.WORK.get());
      return stored == null ? ForgeWork.START : stored.toWork();
   }

   public int planIndex() {
      ForjaComponents.Work stored = main().get(ForjaComponents.WORK.get());
      return stored == null ? 0 : stored.plan();
   }

   private void store(ForgeWork work, int plan) {
      main().set(ForjaComponents.WORK.get(), ForjaComponents.Work.of(work, plan));
   }

   public void cyclePlan(int delta, Player player) {
      List<Plan> plans = plans(player);
      if (!plans.isEmpty()) {
         store(work(), Math.floorMod(planIndex() + delta, plans.size()));
         setChanged();
      }
   }

   public void selectPlan(int index, Player player) {
      if (index >= 0 && index < plans(player).size()) {
         store(work(), index);
         setChanged();
      }
   }

   // --- Calor -----------------------------------------------------------------------------------

   /**
    * La pieza que pone el calor: siempre la de abajo.
    *
    * <p>Es el reparto de todo el yunque —abajo el metal al rojo, arriba lo que se le junta—, y por eso el
    * calor no depende de lo que se esté haciendo. Antes reforzar era la excepción, con el lingote arriba, y
    * esa excepción era justo la que hacía que al poner la pieza arriba no cambiase nada.
    */
   private ItemStack heated() {
      return main();
   }

   private static int heatOf(ItemStack stack) {
      return stack.isEmpty() ? 0 : stack.getOrDefault(ForjaComponents.HEAT.get(), 0);
   }

   /** Golpes que le quedan a la pieza caliente antes de enfriarse. */
   public int charges() {
      return charges(null);
   }

   public int charges(Player player) {
      return heatOf(main());
   }

   public boolean canWork() {
      return canWork(null);
   }

   public boolean canWork(Player player) {
      return plan(player) != null && !this.items.get(SLOT_HAMMER).isEmpty() && charges(player) > 0;
   }

   // --- Soldar ----------------------------------------------------------------------------------

   /** Si se pueden soldar los dos lingotes: del mismo metal, sueltos, al rojo, y con martillo. */
   public boolean canWeld() {
      Optional<Piece> first = Piece.of(main());
      Optional<Piece> other = Piece.of(second());
      return first.isPresent() && other.isPresent()
         && first.get().ingots() == 1 && other.get().ingots() == 1
         && first.get().metal() == other.get().metal()
         && first.get().metal().makesHeads()
         && heatOf(main()) > 0 && heatOf(second()) > 0
         && !this.items.get(SLOT_HAMMER).isEmpty();
   }

   /** Suelda los dos lingotes en uno doble, que sale tan caliente como el más frío de los dos. */
   public void weld(Player player) {
      if (!canWeld()) {
         player.displayClientMessage(Component.translatable("forja.anvil.cant_weld"), true);
         return;
      }

      var metal = Piece.of(main()).get().metal();
      var doubled = ForjaItems.doubleIngot(metal);
      if (doubled.isEmpty()) {
         return;
      }

      int heat = Math.min(heatOf(main()), heatOf(second()));
      ItemStack result = new ItemStack(doubled.get());
      result.set(ForjaComponents.HEAT.get(), heat);
      this.items.set(SLOT_INPUT, result);
      second().shrink(1);
      wearHammer(player);
      effects();
      sound(SoundEvents.ANVIL_USE, 0.5F, 1.2F);
      player.displayClientMessage(Component.translatable("forja.anvil.welded", result.getHoverName()), true);
      setChanged();
   }

   // --- Golpear ---------------------------------------------------------------------------------

   /**
    * Da un golpe. Si con él la pieza queda en el objetivo y cumple las reglas, se convierte en lo que
    * diga el plan, con su calidad puesta.
    */
   public void hit(Player player, ForgeStep step) {
      Plan plan = plan(player);
      if (plan == null || !canWork(player)) {
         if (plan != null && charges(player) <= 0) {
            player.displayClientMessage(Component.translatable("forja.anvil.cold"), true);
         } else if (plan == null) {
            explainJewel(player);
         }

         return;
      }

      ForgeWork work = work().apply(step);
      int planIndex = planIndex();
      ItemStack hot = heated();
      hot.set(ForjaComponents.HEAT.get(), Math.max(0, heatOf(hot) - 1));
      store(work, planIndex);
      wearHammer(player);
      effects();

      List<ForgeRule> rules = plan.rules();
      int target = plan.target(seed());
      if (work.isComplete(target, rules, 0)) {
         finish(player, plan, work.quality(target, rules));
      } else if (charges(player) <= 0) {
         sound(SoundEvents.FIRE_EXTINGUISH, 0.3F, 1.4F);
         player.displayClientMessage(Component.translatable("forja.anvil.cold"), true);
      }

      setChanged();
   }

   /**
    * La pieza terminada. Una cabeza sale con la calidad de este forjado; un arma reforzada, también:
    * reforzar puede mejorarla o estropearla, según lo bien que salga.
    */
   private void finish(Player player, Plan plan, ForgeQuality quality) {
      if (plan.kind() == Kind.JEWEL) {
         finishJewel(player, plan, quality);
         return;
      }

      ItemStack result = plan.result().copy();
      result.set(ForjaComponents.QUALITY.get(), quality.key());
      result.remove(ForjaComponents.WORK.get());
      result.remove(ForjaComponents.HEAT.get());
      // El resultado se queda abajo y lo de arriba se gasta: al reforzar, el arma de diamante que se
      // consume está arriba, y el lingote de netherita de abajo es el que se convierte en ella.
      this.items.set(SLOT_INPUT, result);
      if (plan.kind() == Kind.REINFORCE) {
         second().shrink(1);
      }

      sound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.0F);
      player.displayClientMessage(Component.translatable(
         "forja.anvil.done", result.getHoverName(), Component.translatable("forja.quality." + quality.key())
      ), true);
   }

   /**
    * Una gema engarzada. Si a la pieza le quedan huecos, se queda a medias con esta calidad anotada; si era
    * la última, se convierte en la joya de verdad y su calidad es la media de todas.
    *
    * <p>La gema se gasta del segundo hueco. La media la hace {@link com.forja.jewel.JewelProgress}, y como
    * ninguna gema puede salir obra maestra a martillo, tampoco puede salirlo la joya: ésa es de la línea de
    * Create y de los cofres de una raid, no de un yunque.
    */
   private void finishJewel(Player player, Plan plan, ForgeQuality quality) {
      com.forja.jewel.JewelProgress before = plan.result().get(ForjaComponents.JEWEL.get());
      if (before == null || plan.gem() == null) {
         return;
      }

      com.forja.jewel.JewelProgress work = before.with(plan.gem(), quality);
      second().shrink(1);

      int sockets = sockets(player, work);
      if (sockets > 0 && work.complete(sockets)) {
         ItemStack jewel = com.forja.compat.jewel.Jewelry.finish(player.level().registryAccess(), work);
         if (!jewel.isEmpty()) {
            jewel.set(ForjaComponents.QUALITY.get(), work.quality().key());
            this.items.set(SLOT_INPUT, jewel);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.4F);
            player.displayClientMessage(Component.translatable(
               "forja.anvil.done", jewel.getHoverName(),
               Component.translatable("forja.quality." + work.quality().key())
            ), true);
            return;
         }
      }

      // Todavía le faltan piedras: se queda a medias, fría, y hay que volver a la fragua.
      ItemStack blank = new ItemStack(ForjaItems.JEWEL_BLANK.get());
      blank.set(ForjaComponents.JEWEL.get(), work);
      this.items.set(SLOT_INPUT, blank);
      sound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.2F);
      player.displayClientMessage(Component.translatable(
         "forja.anvil.socket", work.filled(), sockets,
         Component.translatable("forja.quality." + quality.key())
      ), true);
   }

   /** Cuántas gemas pide el patrón de esta pieza, o 0 si no se puede saber. */
   private int sockets(Player player, com.forja.jewel.JewelProgress work) {
      return com.forja.compat.jewel.Jewelry.pattern(player.level().registryAccess(), work.pattern())
         .flatMap(com.forja.compat.jewel.Jewelry::spec)
         .map(com.forja.jewel.JewelSpec::sockets)
         .orElse(0);
   }

   /**
    * Por qué no sale plan de joyería, habiendo una gema arriba.
    *
    * <p>Se dice al abrir la lista de planes y al martillear en vano, que son los dos momentos en los que el
    * jugador está buscando la receta. Y **se dice aunque haya otros planes**: con un lingote al rojo abajo
    * siempre salen las cabezas de arma, así que si solo mirásemos «no hay ningún plan» el yunque se quedaría
    * callado justo cuando hace falta que hable, que es lo que pasó.
    *
    * <p>El número de patrones conocidos va en el mensaje a propósito: sin él, «esta gema no sirve» y «no sabes
    * ningún patrón» se confunden, y son dos problemas distintos.
    */
   public void explainJewel(Player player) {
      if (!com.forja.compat.jewel.Jewelry.present() || !com.forja.plan.ForgePlans.isGem(player, second())) {
         return;
      }

      if (plans(player).stream().anyMatch(plan -> plan.kind() == Kind.JEWEL)) {
         return;
      }

      if (!com.forja.plan.ForgePlans.workable(main())) {
         player.displayClientMessage(Component.translatable("forja.jewel.need_metal"), true);
         return;
      }

      if (charges(player) <= 0) {
         player.displayClientMessage(Component.translatable("forja.anvil.cold"), true);
         return;
      }

      var conocidos = com.forja.compat.jewel.Jewelry.known(player);
      // Lo mismo al log, y con más detalle: el mensaje en pantalla es para el jugador y esto es para quien
      // tenga que arreglarlo. Solo se escribe cuando algo ya ha ido mal, así que no ensucia.
      com.forja.Forja.LOGGER.info(
         "joyería: {} patrones conocidos {}, abajo {}, arriba {} (gema: {})",
         conocidos.size(), conocidos, main(), second(),
         com.forja.plan.ForgePlans.isGem(player, second()));
      if (conocidos.isEmpty()) {
         player.displayClientMessage(Component.translatable("forja.jewel.no_patterns"), true);
         return;
      }

      var piece = Piece.of(main());
      if (piece.isPresent()) {
         String metal = piece.get().metal().key();
         if (conocidos.stream().noneMatch(spec -> spec.allows(metal))) {
            player.displayClientMessage(Component.translatable(
               "forja.jewel.metal_too_good", Component.translatable("forja.metal." + metal), conocidos.size()), true);
            return;
         }
      }

      player.displayClientMessage(Component.translatable("forja.jewel.gem_not_allowed", conocidos.size()), true);
   }

   /** El martillo se gasta con cada golpe, como en TFC. */
   private void wearHammer(Player player) {
      if (this.level instanceof ServerLevel server) {
         this.items.get(SLOT_HAMMER).hurtAndBreak(1, server, player instanceof ServerPlayer serverPlayer ? serverPlayer : null, item -> {});
      }
   }

   /** El martillazo y las chispas: se oyen y se ven desde fuera del menú. */
   private void effects() {
      sound(ForjaSounds.ANVIL_HIT.get(), 0.4F, 1.0F);
      if (this.level instanceof ServerLevel server) {
         var random = server.getRandom();
         double x = this.worldPosition.getX() + 0.2 + random.nextDouble() * 0.6;
         double y = this.worldPosition.getY() + 0.8 + random.nextDouble() * 0.2;
         double z = this.worldPosition.getZ() + 0.2 + random.nextDouble() * 0.6;
         server.sendParticles(ParticleTypes.SMALL_FLAME, x, y, z, 5, 0.0, 0.0, 0.0, 0.05);
      }
   }

   private void sound(SoundEvent sound, float volume, float pitch) {
      if (this.level != null) {
         this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
      }
   }

   // --- Container -------------------------------------------------------------------------------

   @Override
   public int getContainerSize() {
      return this.items.size();
   }

   @Override
   public boolean isEmpty() {
      return this.items.stream().allMatch(ItemStack::isEmpty);
   }

   @Override
   public ItemStack getItem(int slot) {
      return this.items.get(slot);
   }

   @Override
   public ItemStack removeItem(int slot, int amount) {
      ItemStack taken = ContainerHelper.removeItem(this.items, slot, amount);
      setChanged();
      return taken;
   }

   @Override
   public ItemStack removeItemNoUpdate(int slot) {
      return ContainerHelper.takeItem(this.items, slot);
   }

   @Override
   public void setItem(int slot, ItemStack stack) {
      this.items.set(slot, stack);
      setChanged();
   }

   /** Una pieza por hueco: se trabaja de una en una. */
   @Override
   public int getMaxStackSize() {
      return 1;
   }

   @Override
   public boolean stillValid(Player player) {
      return this.level != null
         && this.level.getBlockEntity(this.worldPosition) == this
         && player.distanceToSqr(this.worldPosition.getCenter()) <= 64.0;
   }

   @Override
   public void clearContent() {
      this.items.clear();
      forgetPlans();
   }

   @Override
   public void setChanged() {
      forgetPlans();
      super.setChanged();
   }

   public SimpleContainer contents() {
      return new SimpleContainer(this.items.toArray(new ItemStack[0]));
   }

   @Override
   protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.loadAdditional(tag, registries);
      this.items.clear();
      ContainerHelper.loadAllItems(tag, this.items, registries);
   }

   @Override
   protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.saveAdditional(tag, registries);
      ContainerHelper.saveAllItems(tag, this.items, registries);
   }

   @Override
   public Component getDisplayName() {
      return Component.translatable("container.forja.anvil");
   }

   @Override
   public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
      return new AnvilMenu(id, inventory, this, player);
   }
}
