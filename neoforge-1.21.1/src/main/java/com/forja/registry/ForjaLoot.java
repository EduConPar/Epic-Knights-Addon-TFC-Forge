package com.forja.registry;

import com.forja.Forja;
import com.forja.loot.RemoveItemsModifier;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Los modificadores de botín del mod. */
public final class ForjaLoot {
   public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFIERS =
      DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Forja.MOD_ID);

   public static final Supplier<MapCodec<RemoveItemsModifier>> REMOVE_ITEMS = MODIFIERS.register("quitar_objetos", () -> RemoveItemsModifier.CODEC);

   private ForjaLoot() {
   }
}
