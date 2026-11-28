package com.forja.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Quita unos objetos de todo el botín que se genere: cofres, arqueología, lo que sea.
 *
 * <p>Se hace aquí y no tocando las tablas de botín porque así da igual de dónde venga el objeto: los
 * cofres de los bastiones de Minecraft o una estructura de otro mod que también lo meta.
 */
public class RemoveItemsModifier extends LootModifier {
   public static final MapCodec<RemoveItemsModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
      .and(BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("objetos").forGetter(modifier -> modifier.items))
      .apply(instance, RemoveItemsModifier::new));

   private final List<Item> items;

   public RemoveItemsModifier(LootItemCondition[] conditions, List<Item> items) {
      super(conditions);
      this.items = List.copyOf(items);
   }

   @Override
   protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
      loot.removeIf(stack -> this.items.contains(stack.getItem()));
      return loot;
   }

   @Override
   public MapCodec<? extends IGlobalLootModifier> codec() {
      return CODEC;
   }
}
