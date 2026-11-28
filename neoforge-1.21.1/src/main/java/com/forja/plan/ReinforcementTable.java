package com.forja.plan;

import com.forja.Forja;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Qué pieza de diamante se convierte en cuál al reforzarla, en {@code data/<lo que sea>/forja_refuerzos/}.
 *
 * <p>La genera {@code tools/desactivar_recetas.py} a partir de las recetas de mesa de herrería que anula:
 * cada una decía de qué pieza sale qué pieza de netherita, y eso es justo lo que el yunque necesita saber.
 * Así se cubren también las que no se llaman igual, como la armadura de caballo de netherita, que es de
 * otro mod distinto al de la de diamante.
 */
public final class ReinforcementTable extends SimpleJsonResourceReloadListener {
   private static final Map<Item, Item> LOADED = new HashMap<>();
   /** Las que salen de una etiqueta y no de un objeto concreto, en el orden en que se leyeron. */
   private static final java.util.List<java.util.Map.Entry<net.minecraft.tags.TagKey<Item>, Item>> BY_TAG = new java.util.ArrayList<>();

   public ReinforcementTable() {
      super(new GsonBuilder().create(), "forja_refuerzos");
   }

   @Override
   protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
      LOADED.clear();
      BY_TAG.clear();
      files.values().forEach(json -> {
         var table = json.getAsJsonObject().getAsJsonObject("refuerzos");
         if (table == null) {
            return;
         }

         table.entrySet().forEach(entry -> {
            Item result = item(entry.getValue().getAsString());
            if (entry.getKey().startsWith("#")) {
               ResourceLocation tag = ResourceLocation.tryParse(entry.getKey().substring(1));
               if (tag != null && result != Items.AIR) {
                  BY_TAG.add(java.util.Map.entry(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, tag), result));
               }

               return;
            }

            Item base = item(entry.getKey());
            // Las de mods que no están en el pack se saltan solas.
            if (base != Items.AIR && result != Items.AIR) {
               LOADED.put(base, result);
            }
         });
      });

      Forja.LOGGER.info("Cargados {} refuerzos a netherita ({} por etiqueta)", LOADED.size() + BY_TAG.size(), BY_TAG.size());
   }

   private static Item item(String id) {
      ResourceLocation location = ResourceLocation.tryParse(id);
      return location == null ? Items.AIR : BuiltInRegistries.ITEM.get(location);
   }

   /**
    * Si este objeto es el resultado de reforzar algo.
    *
    * <p>Lo usa la línea de Create para saber a qué salidas hay que ponerles calidad: las cabezas la
    * llevan siempre, y las piezas reforjadas también, porque el fuego con el que se reforjaron es lo
    * que decide lo buenas que quedan.
    */
   public static boolean isResult(Item item) {
      return LOADED.containsValue(item) || BY_TAG.stream().anyMatch(entry -> entry.getValue() == item);
   }

   public static Optional<Item> of(Item diamond) {
      Item exact = LOADED.get(diamond);
      if (exact != null) {
         return Optional.of(exact);
      }

      var holder = diamond.builtInRegistryHolder();
      return BY_TAG.stream().filter(entry -> holder.is(entry.getKey())).map(java.util.Map.Entry::getValue).findFirst();
   }
}
