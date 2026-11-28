package com.forja;

import com.forja.item.QualityEffects;
import com.forja.net.AnvilPayloads;
import com.forja.registry.ForjaBlocks;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaItems;
import com.forja.registry.ForjaMenus;
import com.forja.registry.ForjaRecipes;
import com.forja.registry.ForjaSounds;
import com.forja.registry.ForjaTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forjar las armas de Epic Knights y Epic Fight a martillo, como en TerraFirmaCraft.
 *
 * <p>El lingote sale del horno como siempre; se pone al rojo en la fragua; en el yunque se convierte en
 * la cabeza del arma, y lo limpio que se forje decide su calidad; en la mesa, cabeza y empuñadura dan el
 * arma. El minijuego vive entero en {@link com.forja.forge}, sin Minecraft, para probarlo sin el juego.
 */
@Mod(Forja.MOD_ID)
public class Forja {
   public static final String MOD_ID = "forja";
   public static final Logger LOGGER = LoggerFactory.getLogger("Forja");

   public Forja(IEventBus modBus) {
      ForjaComponents.REGISTRY.register(modBus);
      ForjaBlocks.BLOCKS.register(modBus);
      ForjaBlocks.BLOCK_ENTITIES.register(modBus);
      ForjaItems.ITEMS.register(modBus);
      ForjaMenus.REGISTRY.register(modBus);
      ForjaTab.REGISTRY.register(modBus);
      ForjaSounds.REGISTRY.register(modBus);
      ForjaRecipes.SERIALIZERS.register(modBus);
      com.forja.registry.ForjaLoot.MODIFIERS.register(modBus);
      com.forja.compat.OiledBurner.ATTACHMENTS.register(modBus);

      modBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
         var registrar = event.registrar("1");
         registrar.playToServer(AnvilPayloads.Step.TYPE, AnvilPayloads.Step.CODEC, AnvilPayloads::handleStep);
         registrar.playToServer(AnvilPayloads.Plan.TYPE, AnvilPayloads.Plan.CODEC, AnvilPayloads::handlePlan);
         registrar.playToServer(AnvilPayloads.Weld.TYPE, AnvilPayloads.Weld.CODEC, AnvilPayloads::handleWeld);
         registrar.playToServer(AnvilPayloads.RequestPlans.TYPE, AnvilPayloads.RequestPlans.CODEC, AnvilPayloads::handleRequestPlans);
         registrar.playToServer(AnvilPayloads.SelectPlan.TYPE, AnvilPayloads.SelectPlan.CODEC, AnvilPayloads::handleSelectPlan);
         // La lista vuelve al cliente, que es quien abre la pantalla; en un servidor dedicado no hay nada que abrir.
         registrar.playToClient(AnvilPayloads.PlanList.TYPE, AnvilPayloads.PlanList.CODEC, (payload, context) ->
            context.enqueueWork(() -> {
               if (FMLEnvironment.dist.isClient()) {
                  com.forja.client.PlanScreenOpener.open(payload);
               }
            }));

         // El blaze negro solo se ve en el cliente; en un servidor dedicado no hay nada que pintar.
         registrar.playToClient(com.forja.net.BurnerPayloads.Oiled.TYPE, com.forja.net.BurnerPayloads.Oiled.CODEC,
            (payload, context) -> context.enqueueWork(() -> {
               if (FMLEnvironment.dist.isClient()) {
                  com.forja.client.OiledBurners.set(payload.pos(), payload.until());
               }
            }));
      });

      // A quien le llega un trozo de mundo hay que contarle qué quemadores de dentro están aceitados.
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
         net.neoforged.neoforge.event.level.ChunkWatchEvent.Sent.class, com.forja.net.BurnerPayloads::catchUp);

      QualityEffects.register();

      // La línea del multiplicador en la joya, solo si el mod de joyería está: sin él no hay joyas.
      if (net.neoforged.fml.ModList.get().isLoaded("irons_jewelry")) {
         com.forja.jewel.JewelTooltip.register();
      }


      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.AddReloadListenerEvent.class,
         event -> event.addListener(new com.forja.plan.ReinforcementTable()));

   }
}
