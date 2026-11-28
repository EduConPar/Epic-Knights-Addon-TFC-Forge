package com.forja.menu;

import com.forja.block.AnvilBlockEntity;
import com.forja.forge.ForgeHistory;
import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import com.forja.metal.ForgeMetal;
import com.forja.plan.ForgePlans.Plan;
import com.forja.plan.Piece;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaItems;
import com.forja.registry.ForjaMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Lo que la pantalla del yunque necesita saber.
 *
 * <p>Todo lo que se dibuja viaja como enteros por el {@link ContainerData} del contenedor, que se
 * sincroniza solo: la barra, el objetivo, las tres reglas, los tres últimos golpes, el calor, el plan y
 * lo que sale de él.
 */
public class AnvilMenu extends AbstractContainerMenu {
   public static final int DATA_WORK = 0;
   public static final int DATA_TARGET = 1;
   public static final int DATA_RULES = 2;   // 2, 3 y 4
   public static final int DATA_HISTORY = 5; // 5, 6 y 7
   public static final int DATA_CHARGES = 8;
   public static final int DATA_PLAN = 9;
   public static final int DATA_PLANS = 10;
   /**
    * Lo que sale del plan elegido: id numérico de registro más uno (cero es «nada»), partido en dos
    * porque Minecraft manda estos datos como {@code short} y en un pack grande los ids pasan de 32767.
    */
   public static final int DATA_RESULT = 11;
   public static final int DATA_RESULT_HIGH = 12;
   /** El metal del resultado, para pintar la cabeza de su color en el botón. Cero es «ninguno». */
   public static final int DATA_RESULT_METAL = 13;
   public static final int DATA_CAN_WELD = 14;
   public static final int DATA_SIZE = 15;

   private final Container container;
   private final ContainerData data;
   private final BlockPos pos;

   public AnvilMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
      this(id, inventory, new SimpleContainer(3), new SimpleContainerData(DATA_SIZE), buffer.readBlockPos());
   }

   public AnvilMenu(int id, Inventory inventory, AnvilBlockEntity anvil, Player player) {
      this(id, inventory, anvil, new AnvilData(anvil, player), anvil.getBlockPos());
   }

   private AnvilMenu(int id, Inventory inventory, Container container, ContainerData data, BlockPos pos) {
      super(ForjaMenus.ANVIL.get(), id);
      this.container = container;
      this.data = data;
      this.pos = pos;

      checkContainerSize(container, 3);
      addDataSlots(data);

      // Los huecos de TerraFirmaCraft: la pieza abajo a la izquierda, el segundo lingote arriba y el
      // martillo abajo a la derecha. El hueco de fundente que tenía su textura aquí no existe.
      addSlot(new Slot(container, AnvilBlockEntity.SLOT_INPUT, 22, 76) {
         @Override
         public boolean mayPlace(ItemStack stack) {
            // Abajo solo metal al rojo: un lingote, uno doble o una joya a medio engarzar. Es el hueco que
            // lleva el calor y el trabajo, así que lo que se le junta no cabe aquí y no hay forma de
            // confundirse.
            return com.forja.plan.ForgePlans.workable(stack);
         }

         @Override
         public int getMaxStackSize() {
            return 1;
         }
      });
      // Arriba, lo que se le junta a la pieza de abajo: el lingote que se suelda, la pieza de diamante que se
      // refuerza, o la gema que se engarza.
      addSlot(new Slot(container, AnvilBlockEntity.SLOT_SECOND, 22, 20) {
         @Override
         public boolean mayPlace(ItemStack stack) {
            return com.forja.plan.ForgePlans.joinable(inventory.player, stack);
         }

         @Override
         public int getMaxStackSize() {
            return 1;
         }
      });
      addSlot(new Slot(container, AnvilBlockEntity.SLOT_HAMMER, 138, 76) {
         @Override
         public boolean mayPlace(ItemStack stack) {
            return stack.is(ForjaItems.HAMMER.get());
         }
      });

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 125 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         addSlot(new Slot(inventory, col, 8 + col * 18, 183));
      }
   }

   public BlockPos pos() {
      return this.pos;
   }

   public int work() {
      return this.data.get(DATA_WORK);
   }

   public int target() {
      return this.data.get(DATA_TARGET);
   }

   public int charges() {
      return this.data.get(DATA_CHARGES);
   }

   public int planIndex() {
      return this.data.get(DATA_PLAN);
   }

   public int planCount() {
      return this.data.get(DATA_PLANS);
   }

   public boolean canWeld() {
      return this.data.get(DATA_CAN_WELD) != 0;
   }

   public boolean canWork() {
      return planCount() > 0 && charges() > 0 && !this.container.getItem(AnvilBlockEntity.SLOT_HAMMER).isEmpty();
   }

   /** Lo que sale del plan elegido, con su metal puesto para que se pinte de su color. */
   public ItemStack result() {
      int stored = (this.data.get(DATA_RESULT) & 0x7FFF) | (this.data.get(DATA_RESULT_HIGH) << 15);
      if (stored <= 0) {
         return ItemStack.EMPTY;
      }

      ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.byId(stored - 1));
      int metal = this.data.get(DATA_RESULT_METAL);
      if (metal > 0 && metal <= ForgeMetal.values().length) {
         stack.set(ForjaComponents.METAL.get(), ForgeMetal.values()[metal - 1].key());
      }

      return stack;
   }

   /**
    * Lo que se pinta en el botón de plan: lo mismo que {@link #result()}, salvo en las joyas, que se enseñan
    * como en la lista de planes —la joya de verdad si esa gema la termina—.
    *
    * <p>Del servidor solo llega qué objeto es, y una joya sin sus partes se dibuja como un aro gris. Así que
    * el plan se vuelve a sacar aquí con lo que el cliente ya tiene: los dos huecos y los patrones del
    * jugador. Si su lista no cuadra con la del servidor, se queda lo de siempre.
    */
   public ItemStack displayResult(Player player) {
      ItemStack base = result();
      if (!(base.getItem() instanceof com.forja.item.JewelBlankItem)) {
         return base;
      }

      List<Plan> plans = com.forja.plan.ForgePlans.forAnvil(
         this.container.getItem(AnvilBlockEntity.SLOT_INPUT), this.container.getItem(AnvilBlockEntity.SLOT_SECOND), player);
      if (plans.isEmpty() || plans.size() != planCount()) {
         return base;
      }

      Plan plan = plans.get(Math.floorMod(planIndex(), plans.size()));
      return plan.kind() == com.forja.plan.ForgePlans.Kind.JEWEL
         ? com.forja.compat.jewel.Jewelry.preview(player.level().registryAccess(), plan.result(), plan.gem())
         : base;
   }

   public List<ForgeRule> rules() {
      List<ForgeRule> rules = new ArrayList<>(3);
      for (int i = 0; i < 3; i++) {
         int packed = this.data.get(DATA_RULES + i);
         if (packed > 0) {
            int value = packed - 1;
            rules.add(new ForgeRule(ForgeStep.VALUES[value / 8], ForgeOrder.values()[value % 8]));
         }
      }

      return rules;
   }

   public ForgeHistory history() {
      return new ForgeHistory(
         step(this.data.get(DATA_HISTORY)),
         step(this.data.get(DATA_HISTORY + 1)),
         step(this.data.get(DATA_HISTORY + 2))
      );
   }

   private static ForgeStep step(int stored) {
      return stored <= 0 || stored > ForgeStep.VALUES.length ? null : ForgeStep.VALUES[stored - 1];
   }

   @Override
   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      }

      ItemStack stack = slot.getItem();
      ItemStack copy = stack.copy();
      int inventoryStart = 3;

      if (index < inventoryStart) {
         if (!moveItemStackTo(stack, inventoryStart, this.slots.size(), true)) {
            return ItemStack.EMPTY;
         }
      } else if (stack.is(ForjaItems.HAMMER.get())) {
         // El martillo, a su hueco y a ningún otro.
         if (!moveItemStackTo(stack, AnvilBlockEntity.SLOT_HAMMER, AnvilBlockEntity.SLOT_HAMMER + 1, false)) {
            return ItemStack.EMPTY;
         }
      } else if (com.forja.plan.ForgePlans.workable(stack)) {
         // Metal al rojo: abajo, y si está ocupado arriba, que un lingote también se suelda.
         if (!moveItemStackTo(stack, AnvilBlockEntity.SLOT_INPUT, AnvilBlockEntity.SLOT_SECOND + 1, false)) {
            return ItemStack.EMPTY;
         }
      } else if (!moveItemStackTo(stack, AnvilBlockEntity.SLOT_SECOND, AnvilBlockEntity.SLOT_SECOND + 1, false)) {
         // Todo lo demás —una gema, un arma de diamante— solo cabe arriba.
         return ItemStack.EMPTY;
      }

      if (stack.isEmpty()) {
         slot.set(ItemStack.EMPTY);
      } else {
         slot.setChanged();
      }

      return copy;
   }

   @Override
   public boolean stillValid(Player player) {
      return this.container.stillValid(player);
   }

   /** Empaqueta el estado del yunque en enteros para que viaje con el contenedor. */
   private static class AnvilData implements ContainerData {
      private final AnvilBlockEntity anvil;
      /** Quién tiene la pantalla abierta: hace falta para los planes de joyería, que son suyos. */
      private final Player player;

      AnvilData(AnvilBlockEntity anvil, Player player) {
         this.anvil = anvil;
         this.player = player;
      }

      @Override
      public int get(int index) {
         Plan plan = this.anvil.plan(this.player);
         return switch (index) {
            case DATA_WORK -> this.anvil.work().work();
            case DATA_TARGET -> this.anvil.target(this.player);
            case DATA_RULES, DATA_RULES + 1, DATA_RULES + 2 -> packRule(plan, index - DATA_RULES);
            case DATA_HISTORY -> ordinal(this.anvil.work().history().last());
            case DATA_HISTORY + 1 -> ordinal(this.anvil.work().history().secondLast());
            case DATA_HISTORY + 2 -> ordinal(this.anvil.work().history().thirdLast());
            case DATA_CHARGES -> this.anvil.charges(this.player);
            case DATA_PLAN -> this.anvil.planIndex();
            case DATA_PLANS -> this.anvil.plans(this.player).size();
            case DATA_RESULT -> resultId(plan) & 0x7FFF;
            case DATA_RESULT_HIGH -> resultId(plan) >> 15;
            case DATA_RESULT_METAL -> plan == null ? 0 : ForgeMetal.of(plan.result().get(ForjaComponents.METAL.get()))
               .map(metal -> metal.ordinal() + 1).orElse(0);
            case DATA_CAN_WELD -> this.anvil.canWeld() ? 1 : 0;
            default -> 0;
         };
      }

      @Override
      public void set(int index, int value) {
      }

      @Override
      public int getCount() {
         return DATA_SIZE;
      }

      private static int resultId(Plan plan) {
         return plan == null ? 0 : BuiltInRegistries.ITEM.getId(plan.result().getItem()) + 1;
      }

      private static int packRule(Plan plan, int index) {
         if (plan == null || index >= plan.rules().size()) {
            return 0;
         }

         ForgeRule rule = plan.rules().get(index);
         return rule.type().ordinal() * 8 + rule.order().ordinal() + 1;
      }

      private static int ordinal(ForgeStep step) {
         return step == null ? 0 : step.ordinal() + 1;
      }
   }

   /** Un {@link ContainerData} de mentira para el lado del cliente. */
   private static class SimpleContainerData implements ContainerData {
      private final int[] values;

      SimpleContainerData(int size) {
         this.values = new int[size];
      }

      @Override
      public int get(int index) {
         return this.values[index];
      }

      @Override
      public void set(int index, int value) {
         this.values[index] = value;
      }

      @Override
      public int getCount() {
         return this.values.length;
      }
   }
}
