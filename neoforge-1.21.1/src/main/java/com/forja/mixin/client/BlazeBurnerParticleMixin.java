package com.forja.mixin.client;

import com.forja.client.BlackBlaze;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Un quemador aceitado tampoco echa chispas naranjas: echa humo.
 *
 * <p>Create suelta llamas y humo alrededor del blaze. Aquí se le cambian las llamas por humo cuando arde
 * en negro, dejando el humo que ya echaba: así lo que sale de un quemador aceitado es todo ceniza.
 */
@Mixin(targets = "com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity", remap = false)
public class BlazeBurnerParticleMixin {

   @Redirect(
      method = { "spawnParticles", "spawnParticleBurst" },
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),
      remap = false, require = 0)
   private void forja$humo(Level level, ParticleOptions particle, double x, double y, double z,
                           double vx, double vy, double vz) {
      BlockEntity burner = (BlockEntity) (Object) this;
      boolean black = BlackBlaze.burningBlack(burner);
      boolean flame = particle == ParticleTypes.FLAME || particle == ParticleTypes.SOUL_FIRE_FLAME;
      level.addParticle(black && flame ? ParticleTypes.SMOKE : particle, x, y, z, vx, vy, vz);
   }
}
