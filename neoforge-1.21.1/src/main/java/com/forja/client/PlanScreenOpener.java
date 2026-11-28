package com.forja.client;

import com.forja.net.AnvilPayloads;
import net.minecraft.client.Minecraft;

/**
 * Abre la pantalla de planes cuando llega la lista del servidor.
 *
 * <p>Clase aparte para que el código común no toque nunca {@code Minecraft}: en un servidor dedicado
 * esta clase no llega a cargarse.
 */
public final class PlanScreenOpener {
   public static void open(AnvilPayloads.PlanList payload) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.screen instanceof AnvilScreen anvil && !payload.results().isEmpty()) {
         minecraft.setScreen(new AnvilPlanScreen(anvil, payload));
      }
   }

   private PlanScreenOpener() {
   }
}
