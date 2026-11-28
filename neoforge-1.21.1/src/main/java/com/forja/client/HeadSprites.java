package com.forja.client;

import com.forja.Forja;
import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;

/**
 * Genera las texturas de las cabezas a partir de las armas de verdad, al cargar el atlas.
 *
 * <p>La idea: el agarre de un arma (madera, cuero) es el mismo dibujo en su versión de hierro, de oro y
 * de diamante, y lo que cambia de color es justo el metal. Comparando las variantes píxel a píxel, lo
 * que no cambia es el agarre y se quita; lo que cambia es la hoja o la cabeza y se queda. Luego se tiran
 * las piezas sueltas —el pomo, el regatón de una pica— quedándose con el trozo más grande, y se recorta
 * y centra para que en el inventario se vea grande.
 *
 * <p>No se copia ninguna textura en el jar: se leen las que el jugador tiene instaladas, así que no se
 * redistribuye nada de Epic Knights ni de Epic Fight, y si un resource pack cambia sus armas, las cabezas
 * cambian con ellas. Cuando no hay de dónde sacarla —un arma que es un modelo 3D, o que existe en un solo
 * metal— se usa la forma de TerraFirmaCraft teñida del color del metal.
 */
public final class HeadSprites implements SpriteSource {
   public static final MapCodec<HeadSprites> CODEC = MapCodec.unit(HeadSprites::new);
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "weapon_heads");
   /** Los metales que dan cabezas, y los únicos con los que se compara. */
   private static final ForgeMetal[] HEAD_METALS = { ForgeMetal.IRON, ForgeMetal.GOLD, ForgeMetal.DIAMOND };
   private static final int MIN_SIZE = 16;

   static SpriteSourceType type;

   public static ResourceLocation spriteId(HeadType type, ForgeMetal metal) {
      return ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "item/head/" + type.key() + "_" + metal.key());
   }

   @Override
   public void run(ResourceManager resources, Output output) {
      for (HeadType head : HeadType.values()) {
         for (ForgeMetal metal : HEAD_METALS) {
            ResourceLocation id = spriteId(head, metal);
            output.add(id, loader -> build(resources, head, metal, id));
         }
      }
   }

   @Override
   public SpriteSourceType type() {
      return type;
   }

   private static SpriteContents build(ResourceManager resources, HeadType head, ForgeMetal metal, ResourceLocation id) {
      NativeImage image = image(resources, head, metal);
      return image == null ? null : new SpriteContents(id, new FrameSize(image.getWidth(), image.getHeight()), image, ResourceMetadata.EMPTY);
   }

   /**
    * El dibujo de una cabeza: sacado del arma instalada si se puede, y si no, la forma de TFC.
    *
    * <p>Lo usa también {@link PlanSprites}, que dibuja esa misma cabeza a tinta sobre la hoja del plano.
    */
   static NativeImage image(ResourceManager resources, HeadType head, ForgeMetal metal) {
      NativeImage image = null;
      try {
         image = fromWeapon(resources, head, metal);
      } catch (IOException | RuntimeException e) {
         Forja.LOGGER.debug("No se pudo sacar la cabeza de {} en {}: {}", head.key(), metal.key(), e.toString());
      }

      boolean fromWeapon = image != null;
      if (image == null) {
         image = fallback(resources, head, metal);
      }

      IconTextures.dump(image, head.key() + "_" + metal.key() + (fromWeapon ? "" : "_tfc"));
      return image;
   }

   // --- La cabeza sacada del arma ---------------------------------------------------------------

   private static NativeImage fromWeapon(ResourceManager resources, HeadType head, ForgeMetal metal) throws IOException {
      NativeImage own = load(resources, head, metal).orElse(null);
      if (own == null) {
         return null;
      }

      List<NativeImage> others = new ArrayList<>();
      try {
         // Solo contra hierro, oro y diamante: la de netherita lleva el agarre de otro color (como en
         // vanilla), y con ella el agarre contaría como «parte que cambia» y no se quitaría.
         for (ForgeMetal other : HEAD_METALS) {
            if (other != metal) {
               load(resources, head, other)
                  .filter(image -> image.getWidth() == own.getWidth() && image.getHeight() == own.getHeight())
                  .ifPresent(others::add);
            }
         }

         // Con una sola variante no hay con qué comparar: no se sabe qué es agarre.
         if (others.isEmpty()) {
            return null;
         }

         int width = own.getWidth();
         int height = own.getHeight();
         boolean[] keep = new boolean[width * height];
         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               int pixel = own.getPixelRGBA(x, y);
               if (alpha(pixel) == 0) {
                  continue;
               }

               for (NativeImage other : others) {
                  if (other.getPixelRGBA(x, y) != pixel) {
                     keep[y * width + x] = true;
                     break;
                  }
               }
            }
         }

         keep = largestPiece(keep, width, height);
         return crop(own, keep, width, height);
      } finally {
         own.close();
         others.forEach(NativeImage::close);
      }
   }

   /** La textura del icono del arma en este metal, si es un dibujo plano. */
   private static Optional<NativeImage> load(ResourceManager resources, HeadType head, ForgeMetal metal) throws IOException {
      Optional<ResourceLocation> weapon = head.weaponId(metal);
      return weapon.isEmpty() ? Optional.empty() : IconTextures.load(resources, weapon.get());
   }

   /** Se queda con el trozo más grande: el pomo o el regatón, sueltos, no son parte de la cabeza. */
   private static boolean[] largestPiece(boolean[] keep, int width, int height) {
      int[] piece = new int[keep.length];
      int best = 0;
      int bestSize = 0;
      int next = 0;
      Deque<Integer> pending = new ArrayDeque<>();
      for (int start = 0; start < keep.length; start++) {
         if (!keep[start] || piece[start] != 0) {
            continue;
         }

         next++;
         int size = 0;
         piece[start] = next;
         pending.add(start);
         while (!pending.isEmpty()) {
            int at = pending.poll();
            size++;
            int x = at % width;
            int y = at / width;
            for (int dy = -1; dy <= 1; dy++) {
               for (int dx = -1; dx <= 1; dx++) {
                  int nx = x + dx;
                  int ny = y + dy;
                  if (nx >= 0 && ny >= 0 && nx < width && ny < height) {
                     int near = ny * width + nx;
                     if (keep[near] && piece[near] == 0) {
                        piece[near] = next;
                        pending.add(near);
                     }
                  }
               }
            }
         }

         if (size > bestSize) {
            bestSize = size;
            best = next;
         }
      }

      boolean[] result = new boolean[keep.length];
      for (int i = 0; i < keep.length; i++) {
         result[i] = piece[i] == best && best != 0;
      }

      return result;
   }

   /** Recorta la cabeza y la centra en un cuadrado, para que en el inventario ocupe todo el hueco. */
   private static NativeImage crop(NativeImage source, boolean[] keep, int width, int height) {
      int minX = width;
      int minY = height;
      int maxX = -1;
      int maxY = -1;
      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            if (keep[y * width + x]) {
               minX = Math.min(minX, x);
               minY = Math.min(minY, y);
               maxX = Math.max(maxX, x);
               maxY = Math.max(maxY, y);
            }
         }
      }

      // Si casi no queda nada, el recorte no ha servido: mejor la forma de TFC.
      if (maxX < 0 || (maxX - minX + 1) * (maxY - minY + 1) < 6) {
         return null;
      }

      int cropWidth = maxX - minX + 1;
      int cropHeight = maxY - minY + 1;
      int size = Math.max(MIN_SIZE, Math.max(cropWidth, cropHeight));
      NativeImage result = new NativeImage(size, size, true);
      int offsetX = (size - cropWidth) / 2;
      int offsetY = (size - cropHeight) / 2;
      for (int y = minY; y <= maxY; y++) {
         for (int x = minX; x <= maxX; x++) {
            if (keep[y * width + x]) {
               result.setPixelRGBA(offsetX + x - minX, offsetY + y - minY, source.getPixelRGBA(x, y));
            }
         }
      }

      return result;
   }

   // --- La forma de TFC teñida ------------------------------------------------------------------

   private static NativeImage fallback(ResourceManager resources, HeadType head, ForgeMetal metal) {
      ResourceLocation shape = ResourceLocation.fromNamespaceAndPath(
         Forja.MOD_ID, "textures/item/head_" + head.form().name().toLowerCase(java.util.Locale.ROOT) + ".png"
      );
      var resource = resources.getResource(shape);
      if (resource.isEmpty()) {
         return null;
      }

      try (InputStream stream = resource.get().open()) {
         NativeImage image = NativeImage.read(stream);
         int color = metal.color();
         int red = (color >> 16) & 0xFF;
         int green = (color >> 8) & 0xFF;
         int blue = color & 0xFF;
         for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
               int pixel = image.getPixelRGBA(x, y);
               // NativeImage guarda los píxeles como ABGR.
               int r = (pixel & 0xFF) * red / 255;
               int g = ((pixel >> 8) & 0xFF) * green / 255;
               int b = ((pixel >> 16) & 0xFF) * blue / 255;
               image.setPixelRGBA(x, y, (pixel & 0xFF000000) | (b << 16) | (g << 8) | r);
            }
         }

         return image;
      } catch (IOException e) {
         return null;
      }
   }

   private static int alpha(int pixel) {
      return (pixel >>> 24) & 0xFF;
   }
}
