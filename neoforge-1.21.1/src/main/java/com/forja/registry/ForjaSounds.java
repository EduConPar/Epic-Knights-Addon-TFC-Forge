package com.forja.registry;

import com.forja.Forja;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Los sonidos propios: el martillazo y el fuelle, los dos de TerraFirmaCraft, que publica sus sonidos
 * como CC0.
 */
public final class ForjaSounds {
   public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, Forja.MOD_ID);

   public static final Supplier<SoundEvent> ANVIL_HIT = register("anvil.hit");
   public static final Supplier<SoundEvent> HEARTH_BLOW = register("hearth.blow");

   private static Supplier<SoundEvent> register(String name) {
      return REGISTRY.register(name, () -> SoundEvent.createVariableRangeEvent(
         ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, name)
      ));
   }

   private ForjaSounds() {
   }
}
