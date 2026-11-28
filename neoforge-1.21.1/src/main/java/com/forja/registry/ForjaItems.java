package com.forja.registry;

import com.forja.Forja;
import com.forja.item.DoubleIngotItem;
import com.forja.item.HeadItem;
import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los objetos del mod: bloques, martillo, lingotes propios y las cabezas de arma. */
public final class ForjaItems {
   public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Forja.MOD_ID);

   public static final Supplier<Item> ANVIL = ITEMS.register("anvil", () -> new BlockItem(ForjaBlocks.ANVIL.get(), new Item.Properties()));
   public static final Supplier<Item> HEARTH = ITEMS.register("hearth", () -> new BlockItem(ForjaBlocks.HEARTH.get(), new Item.Properties()));

   /** El martillo: sin él no se puede dar un golpe. Se gasta con cada uno. */
   public static final Supplier<Item> HAMMER = ITEMS.register("hammer", () -> new Item(new Item.Properties().durability(512)));

   /** El lingote de diamante, que no existe en ningún otro sitio. */
   public static final Supplier<Item> DIAMOND_INGOT = ITEMS.register("diamond_ingot", () -> new Item(new Item.Properties()));

   /** La brasa de forja: sale del ensamblaje secuencial, y es el corazón del aceite. */
   public static final Supplier<Item> FORGE_EMBER = ITEMS.register("forge_ember", () -> new Item(new Item.Properties()));

   /** La brasa a medio hacer, la que va dando vueltas por la cinta mientras se monta. */
   public static final Supplier<Item> INCOMPLETE_EMBER = ITEMS.register("incomplete_ember", () -> new Item(new Item.Properties()));

   /** El aceite de forja: puesto en un quemador de Create al rojo vivo, lo lleva más allá. */
   public static final Supplier<Item> FORGE_OIL = ITEMS.register("forge_oil", () -> new Item(new Item.Properties().stacksTo(16)));

   /** El plano que le dice a la máquina qué cabeza hacer. */
   public static final Supplier<Item> PLAN = ITEMS.register("plan", () -> new com.forja.item.PlanItem(new Item.Properties()));

   /** El aro de una joya con las gemas que ya le hayan engarzado. No se equipa: todavía no es joya. */
   public static final Supplier<Item> JEWEL_BLANK = ITEMS.register(
      "jewel_blank", () -> new com.forja.item.JewelBlankItem(new Item.Properties().stacksTo(1)));

   /** Los lingotes dobles, que se sueldan en el yunque y hacen falta para las armas grandes. */
   public static final Map<ForgeMetal, Supplier<Item>> DOUBLE_INGOTS = new EnumMap<>(ForgeMetal.class);

   /** Una cabeza por arma. El metal y la calidad van como componentes. */
   public static final Map<HeadType, Supplier<Item>> HEADS = new EnumMap<>(HeadType.class);

   static {
      for (ForgeMetal metal : ForgeMetal.values()) {
         if (metal.makesHeads()) {
            DOUBLE_INGOTS.put(metal, ITEMS.register(
               "double_" + metal.key() + "_ingot", () -> new DoubleIngotItem(metal, new Item.Properties())
            ));
         }
      }

      for (HeadType type : HeadType.values()) {
         HEADS.put(type, ITEMS.register(type.key() + "_head", () -> new HeadItem(type, new Item.Properties())));
      }
   }

   public static Optional<Item> doubleIngot(ForgeMetal metal) {
      return Optional.ofNullable(DOUBLE_INGOTS.get(metal)).map(Supplier::get);
   }

   public static Item head(HeadType type) {
      return HEADS.get(type).get();
   }

   private ForjaItems() {
   }
}
