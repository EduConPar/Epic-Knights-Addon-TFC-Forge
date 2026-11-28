package com.forja.client;

import com.forja.block.HearthBlockEntity;
import com.forja.registry.ForjaComponents;
import com.forja.registry.ForjaItems;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.IItemDecorator;

/**
 * Pinta el brillo encima de un lingote al rojo, en el inventario: más rojo y más fuerte cuanto más calor
 * le quede, y apagándose según se gastan los golpes en el yunque.
 */
public final class HotDecorator implements IItemDecorator {
   /** Los lingotes que se calientan: los de Minecraft y los propios. */
   public static List<Item> items() {
      List<Item> items = new ArrayList<>(List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.NETHERITE_INGOT));
      items.add(ForjaItems.DIAMOND_INGOT.get());
      ForjaItems.DOUBLE_INGOTS.values().forEach(item -> items.add(item.get()));
      return items;
   }

   @Override
   public boolean render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
      int heat = stack.getOrDefault(ForjaComponents.HEAT.get(), 0);
      if (heat <= 0) {
         return false;
      }

      var sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(HotSprites.spriteId(stack.getItem()));
      if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
         return false;
      }

      // De un rojo oscuro casi apagado a un rojo anaranjado vivo, según lo que le quede de calor.
      float heatFraction = Math.min(1.0F, heat / (float)HearthBlockEntity.CHARGES_MAX);
      float red = 0.55F + 0.45F * heatFraction;
      float green = 0.08F + 0.27F * heatFraction;
      float blue = 0.05F + 0.05F * heatFraction;
      float alpha = 0.35F + 0.65F * heatFraction;

      graphics.pose().pushPose();
      graphics.pose().translate(0.0F, 0.0F, 200.0F);
      RenderSystem.enableBlend();
      graphics.blit(x, y, 0, 16, 16, sprite, red, green, blue, alpha);
      RenderSystem.disableBlend();
      graphics.pose().popPose();
      return true;
   }
}
