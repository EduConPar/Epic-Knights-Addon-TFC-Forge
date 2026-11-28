package com.forja.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Encuentra y lee la textura con la que un objeto se ve en el inventario, leyendo su modelo.
 *
 * <p>Sirve para generar texturas a partir de las de otros mods sin copiarlas: las cabezas de arma
 * ({@link HeadSprites}) y el brillo de los lingotes calientes ({@link HotSprites}).
 */
final class IconTextures {

   /** La imagen del icono de un objeto, si es un dibujo plano. */
   static Optional<NativeImage> load(ResourceManager resources, ResourceLocation item) throws IOException {
      Optional<ResourceLocation> texture = iconTexture(resources, item.withPrefix("item/"), 0);
      if (texture.isEmpty()) {
         return Optional.empty();
      }

      return read(resources, texture.get().withPath(path -> "textures/" + path + ".png"));
   }

   static Optional<NativeImage> read(ResourceManager resources, ResourceLocation file) throws IOException {
      var resource = resources.getResource(file);
      if (resource.isEmpty()) {
         return Optional.empty();
      }

      try (InputStream stream = resource.get().open()) {
         return Optional.of(NativeImage.read(stream));
      }
   }

   /**
    * La textura que se ve en el inventario: la de la perspectiva de GUI si el modelo separa perspectivas
    * (Epic Fight), la de la capa 0 si es plano. Un modelo con elementos es 3D y no tiene un dibujo del que
    * sacar nada.
    */
   private static Optional<ResourceLocation> iconTexture(ResourceManager resources, ResourceLocation model, int depth) throws IOException {
      if (depth > 4) {
         return Optional.empty();
      }

      var resource = resources.getResource(model.withPath(path -> "models/" + path + ".json"));
      if (resource.isEmpty()) {
         return Optional.empty();
      }

      JsonObject json;
      try (Reader reader = resource.get().openAsReader()) {
         json = JsonParser.parseReader(reader).getAsJsonObject();
      }

      if ("neoforge:separate_transforms".equals(string(json, "loader"))) {
         JsonObject perspectives = json.getAsJsonObject("perspectives");
         JsonObject gui = perspectives != null && perspectives.has("gui") ? perspectives.getAsJsonObject("gui") : json.getAsJsonObject("base");
         return gui == null ? Optional.empty() : fromObject(resources, gui, depth);
      }

      return fromObject(resources, json, depth);
   }

   private static Optional<ResourceLocation> fromObject(ResourceManager resources, JsonObject json, int depth) throws IOException {
      if (json.has("elements")) {
         return Optional.empty();
      }

      JsonObject textures = json.getAsJsonObject("textures");
      if (textures != null && textures.has("layer0")) {
         return Optional.ofNullable(ResourceLocation.tryParse(textures.get("layer0").getAsString()));
      }

      String parent = string(json, "parent");
      if (parent == null || parent.endsWith("item/generated") || parent.endsWith("item/handheld")) {
         return Optional.empty();
      }

      ResourceLocation parentId = ResourceLocation.tryParse(parent);
      return parentId == null ? Optional.empty() : iconTexture(resources, parentId, depth + 1);
   }

   private static String string(JsonObject json, String key) {
      JsonElement element = json.get(key);
      return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
   }

   /**
    * En el cliente de pruebas (propiedad {@code forja.dumpHeads}), guarda una textura generada en
    * {@code forja-heads/} para revisarla sin abrir el juego. En un juego normal no hace nada.
    */
   static void dump(NativeImage image, String name) {
      if (image == null || !Boolean.getBoolean("forja.dumpHeads")) {
         return;
      }

      try {
         var folder = java.nio.file.Path.of("forja-heads");
         java.nio.file.Files.createDirectories(folder);
         image.writeToFile(folder.resolve(name + ".png"));
      } catch (IOException e) {
         com.forja.Forja.LOGGER.warn("No se pudo guardar {}: {}", name, e.toString());
      }
   }

   private IconTextures() {
   }
}
