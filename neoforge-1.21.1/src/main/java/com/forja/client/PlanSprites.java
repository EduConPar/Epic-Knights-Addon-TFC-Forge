package com.forja.client;

import com.forja.Forja;
import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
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
 * Un plano distinto por cada cabeza: la hoja de pergamino con esa cabeza dibujada a tinta encima.
 *
 * <p>La silueta sale de la misma cabeza que genera {@link HeadSprites} a partir del arma instalada, así
 * que un plano de alabarda y uno de daga se distinguen de un vistazo sin copiar ninguna textura ajena:
 * lo que se guarda es la silueta, reducida y pasada a tinta.
 */
public final class PlanSprites implements SpriteSource {
   public static final MapCodec<PlanSprites> CODEC = MapCodec.unit(PlanSprites::new);
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "plan_sheets");

   /** La hoja en blanco sobre la que se dibuja. */
   private static final ResourceLocation SHEET =
      ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "textures/item/plan.png");

   /** El hueco de la hoja donde cabe el dibujo, dejando el borde y un margen. */
   private static final int MARGIN = 3;
   /** Cuánto hay que tapar de un píxel de la cabeza para que cuente como tinta. */
   private static final float INK_COVERAGE = 0.3F;
   /** Ojo: NativeImage empaqueta el color al revés, ABGR, no ARGB. */
   private static final int INK = 0xFF18232B;
   private static final int SHADE = 0xFF3E5A6B;

   static SpriteSourceType type;

   public static ResourceLocation spriteId(HeadType head) {
      return ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "item/plan/" + head.key());
   }

   @Override
   public void run(ResourceManager resources, Output output) {
      for (HeadType head : HeadType.values()) {
         ResourceLocation id = spriteId(head);
         output.add(id, loader -> build(resources, head, id));
      }
   }

   @Override
   public SpriteSourceType type() {
      return type;
   }

   private static SpriteContents build(ResourceManager resources, HeadType head, ResourceLocation id) {
      NativeImage sheet;
      try {
         sheet = IconTextures.read(resources, SHEET).orElse(null);
      } catch (java.io.IOException e) {
         Forja.LOGGER.warn("No se puede leer la hoja de los planos", e);
         return null;
      }

      if (sheet == null) {
         return null;
      }

      // Siempre la de hierro: la silueta es la misma en los tres metales y aquí solo importa la forma.
      NativeImage drawing = HeadSprites.image(resources, head, ForgeMetal.IRON);
      if (drawing != null) {
         try {
            ink(sheet, drawing);
         } finally {
            drawing.close();
         }
      }

      IconTextures.dump(sheet, "plano_" + head.key());
      return new SpriteContents(id, new FrameSize(sheet.getWidth(), sheet.getHeight()), sheet, ResourceMetadata.EMPTY);
   }

   /** Dibuja la cabeza encima de la hoja, encogida hasta caber y pasada a tinta. */
   private static void ink(NativeImage sheet, NativeImage drawing) {
      int box = Math.min(sheet.getWidth(), sheet.getHeight()) - 2 * MARGIN;
      if (box <= 0) {
         return;
      }

      // Se encoge por el lado más largo, para que no se deforme.
      float scale = Math.max(drawing.getWidth(), drawing.getHeight()) / (float) box;
      int width = Math.max(1, Math.round(drawing.getWidth() / scale));
      int height = Math.max(1, Math.round(drawing.getHeight() / scale));
      int left = (sheet.getWidth() - width) / 2;
      int top = (sheet.getHeight() - height) / 2;

      boolean[] drawn = new boolean[width * height];
      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            if (covered(drawing, x, y, width, height)) {
               drawn[y * width + x] = true;
               sheet.setPixelRGBA(left + x, top + y, INK);
            }
         }
      }

      // Un punto de sombra bajo la silueta, para que no quede una mancha plana sobre el pergamino.
      for (int y = height - 1; y >= 0; y--) {
         for (int x = 0; x < width; x++) {
            if (drawn[y * width + x] && (y + 1 >= height || !drawn[(y + 1) * width + x])) {
               int below = top + y + 1;
               if (below < sheet.getHeight() - MARGIN + 1) {
                  sheet.setPixelRGBA(left + x, below, SHADE);
               }
            }
         }
      }
   }

   /** Si el trozo de cabeza que cae en este píxel está lo bastante lleno como para pintarlo. */
   private static boolean covered(NativeImage drawing, int x, int y, int width, int height) {
      int x0 = x * drawing.getWidth() / width;
      int x1 = Math.max(x0 + 1, (x + 1) * drawing.getWidth() / width);
      int y0 = y * drawing.getHeight() / height;
      int y1 = Math.max(y0 + 1, (y + 1) * drawing.getHeight() / height);

      int solid = 0;
      for (int sy = y0; sy < y1; sy++) {
         for (int sx = x0; sx < x1; sx++) {
            if ((drawing.getPixelRGBA(sx, sy) >>> 24) > 0x40) {
               solid++;
            }
         }
      }

      return solid >= INK_COVERAGE * (x1 - x0) * (y1 - y0);
   }
}
