package com.forja.block;

import com.forja.registry.ForjaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** El yunque de forja. Se usa con la mano vacía o no, da igual: siempre abre su pantalla. */
public class AnvilBlock extends Block implements EntityBlock {
   private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0);

   public AnvilBlock(Properties properties) {
      super(properties);
   }

   @Override
   public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new AnvilBlockEntity(pos, state);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil) {
         player.openMenu(anvil, buffer -> buffer.writeBlockPos(pos));
      }

      return InteractionResult.CONSUME;
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
      if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AnvilBlockEntity anvil) {
         Containers.dropContents(level, pos, anvil.contents());
      }

      super.onRemove(state, level, pos, newState, moved);
   }

   @Override
   public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type
   ) {
      return null;
   }

   /** Para que el registro no se queje de un bloque sin entidad asociada en el datagen. */
   public static BlockEntityType<AnvilBlockEntity> entityType() {
      return ForjaBlocks.ANVIL_ENTITY.get();
   }
}
