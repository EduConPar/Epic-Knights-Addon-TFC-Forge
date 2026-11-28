package com.forja.block;

import com.forja.compat.HeatSources;
import com.forja.plan.ForgePlans;
import com.forja.plan.Piece;
import com.forja.registry.ForjaBlocks;
import com.forja.registry.ForjaComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La fragua: calienta una pieza para que se pueda trabajar en el yunque.
 *
 * <p>Sin lava debajo no hace nada. Con lava calienta al nivel 1; con una chimenea de ladrillos de tres
 * de alto, al 2; de seis, al 3, que es el único que pone al rojo la netherita. La chimenea la cuenta
 * {@link com.forja.forge.Chimney}.
 *
 * <p>El calor de verdad no se simula. Una pieza caliente es una pieza con golpes disponibles —el
 * componente {@code forja:calor}—, y la fragua solo sabe rellenarlos. Con fuego fuerte debajo
 * aguanta más golpes que con fuego flojo, y la pieza no se enfría mientras siga dentro.
 */
public class HearthBlockEntity extends BlockEntity {
   /** Golpes que aguanta una pieza según el fuego que tenga la fragua debajo: flojo, al rojo, máximo. */
   public static final int CHARGES_LOW = 18;
   public static final int CHARGES_HIGH = 30;
   public static final int CHARGES_MAX = 40;
   /** Ticks que tarda en ponerse al rojo con fuego fuerte; con flojo, el doble. */
   public static final int HEAT_TIME = 100;

   private ItemStack piece = ItemStack.EMPTY;
   private int progress;
   /** El calor y la altura de la chimenea, recalculados una vez por segundo: mirar ladrillos cada tick sobra. */
   private int heat = -1;
   private int chimney;
   private int checkedAt = Integer.MIN_VALUE;

   public HearthBlockEntity(BlockPos pos, BlockState state) {
      super(ForjaBlocks.HEARTH_ENTITY.get(), pos, state);
   }

   public ItemStack piece() {
      return this.piece;
   }

   /** Solo entran lingotes de los que se trabajan: hierro, oro, diamante y netherita, sueltos o dobles. */
   public boolean accepts(ItemStack stack) {
      return this.piece.isEmpty() && ForgePlans.heatable(stack);
   }

   public void put(ItemStack stack) {
      this.piece = stack.split(1);
      this.progress = 0;
      setChanged();
      syncState();
      if (this.level != null) {
         this.level.playSound(null, this.worldPosition, com.forja.registry.ForjaSounds.HEARTH_BLOW.get(),
            net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1.0F);
      }
   }

   /** El nivel de calor ahora: 0 sin lava debajo; si no, el que dé la chimenea. */
   public int heat() {
      if (this.level == null) {
         return HeatSources.NONE;
      }

      int now = (int)this.level.getGameTime();
      if (this.heat < 0 || now - this.checkedAt >= 20 || now < this.checkedAt) {
         this.checkedAt = now;
         measure();
      }

      return this.heat;
   }

   private void measure() {
      BlockPos pos = this.worldPosition;
      if (!this.level.getFluidState(pos.below()).is(net.minecraft.tags.FluidTags.LAVA)) {
         this.heat = HeatSources.NONE;
         this.chimney = 0;
         return;
      }

      var front = getBlockState().getValue(HearthBlock.FACING);
      this.chimney = com.forja.forge.Chimney.height(new com.forja.forge.Chimney.Probe() {
         @Override
         public boolean isBrick(int x, int y, int z) {
            return HearthBlockEntity.this.level.getBlockState(pos.offset(x, y, z)).is(net.minecraft.world.level.block.Blocks.BRICKS);
         }

         @Override
         public boolean isHollow(int x, int y, int z) {
            return HearthBlockEntity.this.level.getBlockState(pos.offset(x, y, z)).isAir();
         }
      }, front.getStepX(), front.getStepZ());
      this.heat = com.forja.forge.Chimney.level(this.chimney);
   }

   /** «Nivel 2 · chimenea de 4»: para los mensajes de la fragua. */
   public net.minecraft.network.chat.Component describeHeat() {
      int heat = heat();
      if (heat <= HeatSources.NONE) {
         return net.minecraft.network.chat.Component.translatable("forja.hearth.no_lava");
      }

      return net.minecraft.network.chat.Component.translatable("forja.hearth.level", heat, this.chimney);
   }

   /** El calor mínimo que pide la pieza: el de su metal. */
   public int minHeat() {
      return Piece.of(this.piece).map(piece -> piece.metal().minHeat()).orElse(HeatSources.LOW);
   }

   /** Los golpes que aguanta una pieza sacada de una fragua con este calor. */
   public static int chargesAt(int heat) {
      return heat >= HeatSources.MAX ? CHARGES_MAX : heat >= HeatSources.HIGH ? CHARGES_HIGH : CHARGES_LOW;
   }

   /** Cuánto le falta a la pieza para estar lista, de 0 a 100, o -1 si no hay fuego suficiente debajo. */
   public int percent() {
      int heat = heat();
      if (heat < minHeat()) {
         return -1;
      }

      int target = chargesAt(heat);
      if (charges() >= target) {
         return 100;
      }

      int time = heat >= HeatSources.HIGH ? HEAT_TIME : HEAT_TIME * 2;
      return Math.min(99, this.progress * 100 / time);
   }

   public ItemStack take() {
      ItemStack taken = this.piece;
      this.piece = ItemStack.EMPTY;
      this.progress = 0;
      setChanged();
      syncState();
      return taken;
   }

   /** Los golpes que tiene ahora la pieza. */
   public int charges() {
      Integer heat = this.piece.get(ForjaComponents.HEAT.get());
      return heat == null ? 0 : heat;
   }

   /**
    * Pone el estado del bloque al día: encendida si hay lava debajo, llena si hay pieza. Lo normal es
    * que ya lo esté; esto arregla las fraguas de antes de que existieran esos estados.
    */
   private void syncState() {
      if (this.level == null || this.level.isClientSide()) {
         return;
      }

      BlockState state = getBlockState();
      if (!state.hasProperty(HearthBlock.LIT)) {
         return;
      }

      BlockState wanted = state
         .setValue(HearthBlock.LIT, HearthBlock.hasLava(this.level.getFluidState(this.worldPosition.below())))
         .setValue(HearthBlock.FILLED, !this.piece.isEmpty());
      if (wanted != state) {
         this.level.setBlock(this.worldPosition, wanted, net.minecraft.world.level.block.Block.UPDATE_ALL);
      }
   }

   public static void tick(Level level, BlockPos pos, BlockState state, HearthBlockEntity hearth) {
      if (level.getGameTime() % 20 == 0) {
         hearth.syncState();
      }

      if (hearth.piece.isEmpty()) {
         return;
      }

      int heat = hearth.heat();
      if (heat < hearth.minHeat()) {
         // No hay fuego, o no el suficiente: la netherita no se pone al rojo con una hoguera.
         hearth.progress = 0;
         return;
      }

      int target = chargesAt(heat);
      if (hearth.charges() >= target) {
         return;
      }

      hearth.progress++;
      if (level instanceof net.minecraft.server.level.ServerLevel server && hearth.progress % 10 == 0) {
         // Llamitas en la boca de la fragua, y humo saliendo por arriba de la chimenea si la tiene.
         server.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME,
            pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.2, 0.0, 0.2, 0.01);
         if (hearth.chimney > 1) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
               pos.getX() + 0.5, pos.getY() + hearth.chimney + 0.2, pos.getZ() + 0.5, 1, 0.1, 0.0, 0.1, 0.02);
         }
      }

      int time = heat >= HeatSources.HIGH ? HEAT_TIME : HEAT_TIME * 2;
      if (hearth.progress >= time) {
         hearth.progress = 0;
         hearth.piece.set(ForjaComponents.HEAT.get(), target);
         hearth.setChanged();
         // Lista: un chasquido de fuego para que se sepa sin tener que mirar.
         level.playSound(null, pos, net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,
            net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.2F);
      }
   }

   @Override
   protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.loadAdditional(tag, registries);
      this.piece = tag.contains("Piece") ? ItemStack.parseOptional(registries, tag.getCompound("Piece")) : ItemStack.EMPTY;
      this.progress = tag.getInt("Progress");
   }

   @Override
   protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
      super.saveAdditional(tag, registries);
      if (!this.piece.isEmpty()) {
         tag.put("Piece", this.piece.save(registries));
      }

      tag.putInt("Progress", this.progress);
   }
}
