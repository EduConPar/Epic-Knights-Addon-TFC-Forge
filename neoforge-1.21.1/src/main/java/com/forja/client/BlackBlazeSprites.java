package com.forja.client;

import com.forja.Forja;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;

/**
 * El blaze negro: la misma criatura de Create, apagada a carbón.
 *
 * <p>No es un tinte por encima. Se lee la textura del blaze que Create tiene instalada y se le cambia la
 * paleta entera: lo oscuro se va al negro, los medios a un gris de ceniza con un punto de morado, y solo
 * lo más claro —los ojos y las juntas, que es donde el bicho arde— se queda en brasa. Así conserva el
 * dibujo y el contraste en vez de quedar una mancha oscura.
 *
 * <p>Como las cabezas de arma, no se copia ninguna textura ajena al jar: se lee la que el jugador tiene,
 * y si cambia de resource pack, el blaze negro cambia con ella.
 */
public final class BlackBlazeSprites implements SpriteSource {
   public static final MapCodec<BlackBlazeSprites> CODEC = MapCodec.unit(BlackBlazeSprites::new);
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "black_blaze");

   /** Las dos caras del blaze al máximo: quieto y activo. */
   private static final String[] SOURCES = { "blaze_super", "blaze_super_active" };

   /** A dónde va cada tramo de luminancia: sombra, cuerpo, ceniza y brasa. */
   private static final int[][] RAMP = {
      { 0x0A, 0x08, 0x0C },
      { 0x1C, 0x17, 0x22 },
      { 0x3A, 0x31, 0x42 },
      { 0xC2, 0x41, 0x0C },
   };

   static SpriteSourceType type;

   public static ResourceLocation spriteId(boolean active) {
      return ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "block/black_blaze" + (active ? "_active" : ""));
   }

   @Override
   public void run(ResourceManager resources, Output output) {
      for (int i = 0; i < SOURCES.length; i++) {
         ResourceLocation id = spriteId(i == 1);
         String source = SOURCES[i];
         output.add(id, loader -> build(resources, source, id));
      }
   }

   @Override
   public SpriteSourceType type() {
      return type;
   }

   private static SpriteContents build(ResourceManager resources, String source, ResourceLocation id) {
      ResourceLocation file = ResourceLocation.fromNamespaceAndPath("create", "textures/block/" + source + ".png");
      NativeImage image;
      try {
         image = IconTextures.read(resources, file).orElse(null);
      } catch (java.io.IOException e) {
         Forja.LOGGER.debug("Sin la textura del blaze de Create, no hay blaze negro: {}", e.toString());
         return null;
      }

      if (image == null) {
         return null;
      }

      darken(image);
      IconTextures.dump(image, id.getPath().replace("block/", ""));
      return new SpriteContents(id, new FrameSize(image.getWidth(), image.getHeight()), image, ResourceMetadata.EMPTY);
   }

   /** Cambia la paleta píxel a píxel, repartiendo por lo claro que sea cada uno. */
   private static void darken(NativeImage image) {
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            // Ojo: NativeImage empaqueta ABGR, no ARGB.
            int pixel = image.getPixelRGBA(x, y);
            int alpha = pixel >>> 24;
            if (alpha == 0) {
               continue;
            }

            int blue = (pixel >> 16) & 0xFF;
            int green = (pixel >> 8) & 0xFF;
            int red = pixel & 0xFF;
            int light = (int) (0.299 * red + 0.587 * green + 0.114 * blue);
            int[] tone = RAMP[Math.min(RAMP.length - 1, light * RAMP.length / 256)];
            image.setPixelRGBA(x, y, alpha << 24 | tone[2] << 16 | tone[1] << 8 | tone[0]);
         }
      }
   }
}
