package com.forja.client;

import com.forja.Forja;
import com.forja.net.AnvilPayloads;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La pantalla de planes: todo lo que se puede forjar con la pieza, en páginas de dieciocho.
 *
 * <p>Misma textura y misma rejilla que la de TerraFirmaCraft. Se abre encima de la del yunque sin
 * cerrar su contenedor —solo se cambia la pantalla en el cliente—, así que al elegir se vuelve a ella
 * tal cual estaba.
 */
public class AnvilPlanScreen extends Screen {
   private static final ResourceLocation TEXTURE =
      ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "textures/gui/anvil_plan.png");
   private static final int WIDTH = 176;
   private static final int HEIGHT = 166;
   private static final int PER_PAGE = 18;

   private final AnvilScreen parent;
   private final AnvilPayloads.PlanList plans;
   private int page;
   private int left;
   private int top;

   public AnvilPlanScreen(AnvilScreen parent, AnvilPayloads.PlanList plans) {
      super(Component.translatable("forja.plans.title"));
      this.parent = parent;
      this.plans = plans;
      this.page = Math.max(0, plans.selected()) / PER_PAGE;
   }

   @Override
   protected void init() {
      this.left = (this.width - WIDTH) / 2;
      this.top = (this.height - HEIGHT) / 2;
   }

   private int pages() {
      return Math.max(1, (this.plans.results().size() + PER_PAGE - 1) / PER_PAGE);
   }

   private static int slotX(int index) {
      return 7 + (index % 9) * 18;
   }

   private static int slotY(int index) {
      return 17 + (index % PER_PAGE / 9) * 18;
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      super.render(graphics, mouseX, mouseY, partialTick);
      graphics.blit(TEXTURE, this.left, this.top, 0, 0, WIDTH, HEIGHT, 256, 256);
      graphics.drawString(this.font, this.title, this.left + 8, this.top + 6, 0x404040, false);

      List<ItemStack> results = this.plans.results();
      ItemStack hovered = ItemStack.EMPTY;
      for (int i = this.page * PER_PAGE; i < Math.min(results.size(), (this.page + 1) * PER_PAGE); i++) {
         int x = this.left + slotX(i);
         int y = this.top + slotY(i);
         graphics.blit(TEXTURE, x, y, 176, 0, 18, 18, 256, 256);
         graphics.renderItem(results.get(i), x + 1, y + 1);
         if (i == this.plans.selected()) {
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x5000FF00);
         }

         if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
            hovered = results.get(i);
         }
      }

      // Flechas de página, solo si hay adónde ir.
      if (this.page > 0) {
         graphics.blit(TEXTURE, this.left + 7, this.top + 56, 201, 3, 9, 13, 256, 256);
      }

      if (this.page < pages() - 1) {
         graphics.blit(TEXTURE, this.left + 160, this.top + 56, 212, 3, 9, 13, 256, 256);
      }

      if (pages() > 1) {
         Component counter = Component.literal((this.page + 1) + "/" + pages());
         graphics.drawString(this.font, counter, this.left + (WIDTH - this.font.width(counter)) / 2, this.top + 60, 0x404040, false);
      }

      // El inventario se ve, como en su pantalla, aunque aquí no se toca.
      if (this.minecraft != null && this.minecraft.player != null) {
         Inventory inventory = this.minecraft.player.getInventory();
         for (int i = 0; i < 27; i++) {
            graphics.renderItem(inventory.getItem(i + 9), this.left + 8 + (i % 9) * 18, this.top + 84 + (i / 9) * 18);
         }

         for (int i = 0; i < 9; i++) {
            graphics.renderItem(inventory.getItem(i), this.left + 8 + i * 18, this.top + 142);
         }
      }

      if (!hovered.isEmpty()) {
         graphics.renderTooltip(this.font, hovered, mouseX, mouseY);
      }
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      List<ItemStack> results = this.plans.results();
      for (int i = this.page * PER_PAGE; i < Math.min(results.size(), (this.page + 1) * PER_PAGE); i++) {
         int x = this.left + slotX(i);
         int y = this.top + slotY(i);
         if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
            PacketDistributor.sendToServer(new AnvilPayloads.SelectPlan(this.plans.pos(), i));
            back();
            return true;
         }
      }

      if (this.page > 0 && inside(mouseX, mouseY, 7, 56, 9, 13)) {
         this.page--;
         return true;
      }

      if (this.page < pages() - 1 && inside(mouseX, mouseY, 160, 56, 9, 13)) {
         this.page++;
         return true;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= this.left + x && mouseX < this.left + x + width && mouseY >= this.top + y && mouseY < this.top + y + height;
   }

   /** Escape también vuelve al yunque, no cierra todo. */
   @Override
   public void onClose() {
      back();
   }

   private void back() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
