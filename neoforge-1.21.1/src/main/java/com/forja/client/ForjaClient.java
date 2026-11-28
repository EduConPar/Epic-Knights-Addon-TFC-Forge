package com.forja.client;

import com.forja.Forja;
import com.forja.item.HeadItem;
import com.forja.registry.ForjaItems;
import com.forja.registry.ForjaMenus;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

/**
 * Lo que este mod pone en el cliente: la pantalla del yunque y las texturas de las cabezas.
 *
 * <p>Las cabezas las genera {@link HeadSprites} a partir de las armas instaladas, una por arma y metal;
 * el modelo de cada cabeza elige la suya por el metal que lleve, con la propiedad {@code forja:metal}.
 */
@Mod(value = Forja.MOD_ID, dist = Dist.CLIENT)
public class ForjaClient {
   private static final ResourceLocation METAL = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "metal");
   private static final ResourceLocation PLAN = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "plano");

   public ForjaClient(IEventBus modBus) {
      // Los modelos del blaze negro cuelgan de Flywheel, que viene dentro de Create: sin Create no existen.
      if (net.neoforged.fml.ModList.get().isLoaded("create")) {
         BlackBlaze.register();
         com.forja.compat.ponder.ForjaPonder.register();
      }

      // Las posiciones de los quemadores aceitados valen para un mundo; al cambiar de mundo, fuera.
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
         net.neoforged.neoforge.event.level.LevelEvent.Unload.class, event -> {
            if (event.getLevel().isClientSide()) {
               OiledBurners.clear();
            }
         });

      // El aro a medias se dibuja con el renderizador de Iron's Jewelry: su metal y sus gemas ya puestas
      // (ver JewelryModelMixin). Ese modelo usa el cargador de atlas_api, que sin el mod no existe, así que
      // se carga aparte y solo entonces sustituye al plano de siempre.
      if (net.neoforged.fml.ModList.get().isLoaded("irons_jewelry")) {
         var dynamic = net.minecraft.client.resources.model.ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "item/jewel_blank_jewelry"));
         var blank = net.minecraft.client.resources.model.ModelResourceLocation.inventory(
            ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "jewel_blank"));
         modBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional.class,
            event -> event.register(dynamic));
         modBus.addListener(net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult.class, event -> {
            var model = event.getModels().get(dynamic);
            if (model != null) {
               event.getModels().put(blank, model);
            }
         });
      }

      modBus.addListener(RegisterMenuScreensEvent.class,event -> event.register(ForjaMenus.ANVIL.get(), AnvilScreen::new));

      modBus.addListener(RegisterSpriteSourceTypesEvent.class, event -> {
         HeadSprites.type = event.register(HeadSprites.ID, HeadSprites.CODEC);
         HotSprites.type = event.register(HotSprites.ID, HotSprites.CODEC);
         PlanSprites.type = event.register(PlanSprites.ID, PlanSprites.CODEC);
         BlackBlazeSprites.type = event.register(BlackBlazeSprites.ID, BlackBlazeSprites.CODEC);
      });

      // El brillo de los lingotes al rojo, pintado encima en el inventario.
      modBus.addListener(net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent.class, event -> {
         HotDecorator decorator = new HotDecorator();
         HotDecorator.items().forEach(item -> event.register(item, decorator));
      });

      // 1 hierro, 2 oro, 3 diamante: el orden del enum, empezando en uno, que cero es «sin metal».
      modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> {
         for (var head : ForjaItems.HEADS.values()) {
            ItemProperties.register(head.get(), METAL, (stack, level, entity, seed) ->
               HeadItem.metal(stack).map(metal -> metal.ordinal() + 1.0F).orElse(0.0F));
         }

         // Cada plano enseña la cabeza que describe: el orden del enum, empezando en uno.
         ItemProperties.register(ForjaItems.PLAN.get(), PLAN, (stack, level, entity, seed) ->
            com.forja.item.PlanItem.head(stack).map(type -> type.ordinal() + 1.0F).orElse(0.0F));
      }));
   }
}
