package com.forja.registry;

import com.forja.Forja;
import com.forja.block.AnvilBlock;
import com.forja.block.AnvilBlockEntity;
import com.forja.block.HearthBlock;
import com.forja.block.HearthBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;

/** El yunque y la fragua, con sus entidades de bloque. Los objetos van en {@link ForjaItems}. */
public final class ForjaBlocks {
   public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Forja.MOD_ID);
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
      DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Forja.MOD_ID);

   public static final Supplier<Block> ANVIL = BLOCKS.register("anvil", () -> new AnvilBlock(
      BlockBehaviour.Properties.of()
         .mapColor(MapColor.METAL)
         .requiresCorrectToolForDrops()
         .strength(5.0F, 1200.0F)
         .sound(SoundType.ANVIL)
   ));

   public static final Supplier<Block> HEARTH = BLOCKS.register("hearth", () -> new HearthBlock(
      BlockBehaviour.Properties.of()
         .mapColor(MapColor.STONE)
         .requiresCorrectToolForDrops()
         .strength(3.5F)
         .lightLevel(state -> state.getValue(HearthBlock.LIT) ? 13 : 0)
   ));

   public static final Supplier<BlockEntityType<AnvilBlockEntity>> ANVIL_ENTITY = BLOCK_ENTITIES.register(
      "anvil", () -> BlockEntityType.Builder.of(AnvilBlockEntity::new, ANVIL.get()).build(null)
   );

   public static final Supplier<BlockEntityType<HearthBlockEntity>> HEARTH_ENTITY = BLOCK_ENTITIES.register(
      "hearth", () -> BlockEntityType.Builder.of(HearthBlockEntity::new, HEARTH.get()).build(null)
   );

   private ForjaBlocks() {
   }
}
