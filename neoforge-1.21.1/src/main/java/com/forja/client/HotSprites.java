package com.forja.client;

import com.forja.Forja;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.world.item.Item;

/**
 * El brillo de un lingote al rojo, hecho a la medida de cada lingote.
 *
 * <p>El dibujo del brillo es el del lingote caliente de GregTech: un degradado semitransparente que va
 * del naranja al blanco. Pero está pintado para la forma de su lingote, y el de hierro de Minecraft es
 * otro; puesto encima tal cual, se saldría por los bordes. Así que aquí se estira el degradado hasta el
 * rectángulo que ocupa cada lingote y se recorta por su silueta, píxel a píxel. El color final —más rojo
 * cuanto más calor— lo pone {@link HotDecorator} al pintarlo.
 */
public final class HotSprites implements SpriteSource {
   public static final MapCodec<HotSprites> CODEC = MapCodec.unit(HotSprites::new);
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "hot_ingots");
   private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "textures/item/hot_overlay.png");

   static SpriteSourceType type;

   /** El sprite del brillo de un objeto. */
   public static ResourceLocation spriteId(Item item) {
      ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
      return ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "item/hot/" + key.getNamespace() + "_" + key.getPath());
   }

   @Override
   public void run(ResourceManager resources, Output output) {
      for (Item item : HotDecorator.items()) {
         ResourceLocation id = spriteId(item);
         output.add(id, loader -> build(resources, item, id));
      }
   }

   @Override
   public SpriteSourceType type() {
      return type;
   }

   private static SpriteContents build(ResourceManager resources, Item item, ResourceLocation id) {
      try (NativeImage glow = IconTextures.read(resources, GLOW).orElse(null)) {
         if (glow == null) {
            return null;
         }

         NativeImage icon = IconTextures.load(resources, BuiltInRegistries.ITEM.getKey(item)).orElse(null);
         if (icon == null) {
            return null;
         }

         try (icon) {
            NativeImage result = fit(glow, icon);
            IconTextures.dump(result, "caliente_" + id.getPath().replace("item/hot/", ""));
            return new SpriteContents(id, new FrameSize(result.getWidth(), result.getHeight()), result, ResourceMetadata.EMPTY);
         }
      } catch (IOException | RuntimeException e) {
         Forja.LOGGER.debug("No se pudo hacer el brillo de {}: {}", id, e.toString());
         return null;
      }
   }

   /** El degradado estirado sobre el rectángulo de la silueta del lingote, y recortado por ella. */
   private static NativeImage fit(NativeImage glow, NativeImage icon) {
      int[] glowBox = box(glow);
      int[] iconBox = box(icon);
      NativeImage result = new NativeImage(icon.getWidth(), icon.getHeight(), true);
      if (glowBox == null || iconBox == null) {
         return result;
      }

      int glowWidth = glowBox[2] - glowBox[0] + 1;
      int glowHeight = glowBox[3] - glowBox[1] + 1;
      int iconWidth = iconBox[2] - iconBox[0] + 1;
      int iconHeight = iconBox[3] - iconBox[1] + 1;
      for (int y = iconBox[1]; y <= iconBox[3]; y++) {
         for (int x = iconBox[0]; x <= iconBox[2]; x++) {
            if (((icon.getPixelRGBA(x, y) >>> 24) & 0xFF) == 0) {
               continue;
            }

            int gx = glowBox[0] + (x - iconBox[0]) * glowWidth / iconWidth;
            int gy = glowBox[1] + (y - iconBox[1]) * glowHeight / iconHeight;
            result.setPixelRGBA(x, y, glow.getPixelRGBA(gx, gy));
         }
      }

      return result;
   }

   /** El rectángulo que ocupan los píxeles visibles: {minX, minY, maxX, maxY}, o null si no hay ninguno. */
   private static int[] box(NativeImage image) {
      int minX = Integer.MAX_VALUE;
      int minY = Integer.MAX_VALUE;
      int maxX = -1;
      int maxY = -1;
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            if (((image.getPixelRGBA(x, y) >>> 24) & 0xFF) != 0) {
               minX = Math.min(minX, x);
               minY = Math.min(minY, y);
               maxX = Math.max(maxX, x);
               maxY = Math.max(maxY, y);
            }
         }
      }

      return maxX < 0 ? null : new int[] { minX, minY, maxX, maxY };
   }
}
