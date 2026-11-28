package com.forja.registry;

import com.forja.Forja;
import com.forja.menu.AnvilMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Las pantallas con contenedor. */
public final class ForjaMenus {
   public static final DeferredRegister<MenuType<?>> REGISTRY =
      DeferredRegister.create(Registries.MENU, Forja.MOD_ID);

   public static final Supplier<MenuType<AnvilMenu>> ANVIL = REGISTRY.register(
      "anvil",
      () -> IMenuTypeExtension.create(AnvilMenu::new)
   );

   private ForjaMenus() {
   }
}
