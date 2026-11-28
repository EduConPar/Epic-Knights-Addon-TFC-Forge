package com.forja.block;

import com.forja.registry.ForjaBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * La fragua. Clic con la pieza para meterla, con la mano vacía para sacarla, y agachado para ver cómo va.
 *
 * <p>Apagada sin lava debajo; con lava, encendida ({@link #LIT}): textura de fuego y luz. Con una pieza
 * dentro ({@link #FILLED}) echa humo y crepita.
 *
 * <p>Mira hacia quien la coloca: ese es su frente, el único lado que la chimenea deja libre.
 */
public class HearthBlock extends Block implements EntityBlock {
   public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
      net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

   /** Encendida: tiene lava debajo. Cambia la textura y da luz. */
   public static final BooleanProperty LIT = BlockStateProperties.LIT;
   /** Con una pieza dentro: echa humo y suena como un horno (si además está encendida). */
   public static final BooleanProperty FILLED = BooleanProperty.create("filled");

   public HearthBlock(Properties properties) {
      super(properties);
      registerDefaultState(this.stateDefinition.any()
         .setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(LIT, false).setValue(FILLED, false));
   }

   @Override
   protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(FACING, LIT, FILLED);
   }

   @Override
   public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
      return defaultBlockState()
         .setValue(FACING, context.getHorizontalDirection().getOpposite())
         .setValue(LIT, hasLava(context.getLevel().getFluidState(context.getClickedPos().below())));
   }

   public static boolean hasLava(FluidState fluid) {
      return fluid.is(FluidTags.LAVA);
   }

   /** Se enciende y se apaga en cuanto ponen o quitan la lava de debajo. */
   @Override
   protected BlockState updateShape(
      BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos
   ) {
      if (direction == Direction.DOWN) {
         state = state.setValue(LIT, hasLava(neighbor.getFluidState()));
      }

      return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
   }

   /** Encendida y con algo dentro: humo por la boca y por arriba, y el crepitar de un horno. */
   @Override
   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (!state.getValue(LIT) || !state.getValue(FILLED)) {
         return;
      }

      double x = pos.getX() + 0.5;
      double y = pos.getY();
      double z = pos.getZ() + 0.5;
      if (random.nextDouble() < 0.1) {
         level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
      }

      Direction front = state.getValue(FACING);
      double side = random.nextDouble() * 0.6 - 0.3;
      double fx = front.getAxis() == Direction.Axis.X ? front.getStepX() * 0.52 : side;
      double fz = front.getAxis() == Direction.Axis.Z ? front.getStepZ() * 0.52 : side;
      double fy = random.nextDouble() * 6.0 / 16.0;
      level.addParticle(ParticleTypes.SMOKE, x + fx, y + fy, z + fz, 0.0, 0.0, 0.0);
      level.addParticle(ParticleTypes.FLAME, x + fx, y + fy, z + fz, 0.0, 0.0, 0.0);
      if (random.nextInt(3) == 0) {
         level.addParticle(ParticleTypes.LARGE_SMOKE,
            x + random.nextDouble() * 0.5 - 0.25, y + 1.05, z + random.nextDouble() * 0.5 - 0.25, 0.0, 0.03, 0.0);
      }
   }

   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new HearthBlockEntity(pos, state);
   }

   @Override
   protected ItemInteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
   ) {
      if (level.isClientSide()) {
         return ItemInteractionResult.SUCCESS;
      }

      if (level.getBlockEntity(pos) instanceof HearthBlockEntity hearth && hearth.accepts(stack)) {
         hearth.put(stack);
         boolean fire = hearth.heat() >= hearth.minHeat();
         player.displayClientMessage(Component.translatable(
            fire ? "forja.hearth.in" : "forja.hearth.no_fire", hearth.piece().getHoverName()
         ), true);
         return ItemInteractionResult.CONSUME;
      }

      return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (level.getBlockEntity(pos) instanceof HearthBlockEntity hearth) {
         if (hearth.piece().isEmpty()) {
            player.displayClientMessage(Component.translatable("forja.hearth.empty", hearth.describeHeat()), true);
         } else if (player.isShiftKeyDown()) {
            int percent = hearth.percent();
            player.displayClientMessage(percent < 0
               ? Component.translatable("forja.hearth.no_fire", hearth.piece().getHoverName())
               : Component.translatable("forja.hearth.progress", percent, hearth.charges(), hearth.describeHeat()), true);
         } else {
            int charges = hearth.charges();
            ItemStack piece = hearth.take();
            if (!player.addItem(piece)) {
               player.drop(piece, false);
            }

            player.displayClientMessage(Component.translatable("forja.hearth.out", charges), true);
         }
      }

      return InteractionResult.CONSUME;
   }

   @Override
   protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
      if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HearthBlockEntity hearth) {
         net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), hearth.take());
      }

      super.onRemove(state, level, pos, newState, moved);
   }

   @Override
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      if (level.isClientSide() || type != ForjaBlocks.HEARTH_ENTITY.get()) {
         return null;
      }

      return (tickLevel, tickPos, tickState, entity) ->
         HearthBlockEntity.tick(tickLevel, tickPos, tickState, (HearthBlockEntity)entity);
   }
}
