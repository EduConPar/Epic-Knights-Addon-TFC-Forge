package com.forja.client;

import com.forja.Forja;
import com.forja.forge.ForgeHistory;
import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import com.forja.menu.AnvilMenu;
import com.forja.net.AnvilPayloads;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La pantalla del yunque, con la misma maquetación que la de TerraFirmaCraft y su misma textura.
 *
 * <p>Todas las coordenadas salen de su {@code AnvilScreen} y de sus botones: dónde cae cada golpe,
 * dónde van las reglas, los tres últimos golpes y los dos punteros de la barra. Si la textura cambia,
 * es aquí donde hay que tocar.
 */
public class AnvilScreen extends AbstractContainerScreen<AnvilMenu> {
   private static final ResourceLocation TEXTURE =
      ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "textures/gui/anvil.png");

   /** Botón de plan: muestra lo que se va a forjar. Clic izquierdo, siguiente; derecho, anterior. */
   private static final int PLAN_X = 137;
   private static final int PLAN_Y = 56;

   /** Botón de soldar: une los dos lingotes de los huecos de la izquierda en uno doble. */
   private static final int WELD_X = 21;
   private static final int WELD_Y = 56;

   /** La barra: el puntero de la pieza va abajo, el del objetivo arriba. */
   private static final int BAR_X = 11;
   private static final int WORK_Y = 104;
   private static final int TARGET_Y = 98;

   public AnvilScreen(AnvilMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      this.imageWidth = 176;
      this.imageHeight = 207;
      this.inventoryLabelY = 113;
   }

   // --- Dónde va cada golpe, y su icono, en la textura ---------------------------------------------

   private static int buttonX(ForgeStep step) {
      return switch (step) {
         case HIT_LIGHT, HIT_HARD -> 53;
         case HIT_MEDIUM, DRAW -> 71;
         case PUNCH, UPSET -> 89;
         case BEND, SHRINK -> 107;
      };
   }

   private static int buttonY(ForgeStep step) {
      return switch (step) {
         case HIT_LIGHT, HIT_MEDIUM, PUNCH, BEND -> 56;
         case HIT_HARD, DRAW, UPSET, SHRINK -> 74;
      };
   }

   private static int iconX(ForgeStep step) {
      return switch (step) {
         case PUNCH -> 0;
         case BEND -> 16;
         case UPSET -> 32;
         case SHRINK -> 48;
         case HIT_LIGHT -> 64;
         case HIT_MEDIUM -> 80;
         case HIT_HARD -> 96;
         case DRAW -> 112;
      };
   }

   /** Fila de iconos negros (botones); la de encima, en gris, es la de reglas e historial. */
   private static final int ICON_Y = 240;

   /** El marco de cada tipo de regla, en la columna de la derecha de la textura. */
   private static int orderY(ForgeOrder order) {
      return switch (order) {
         case LAST -> 0;
         case SECOND_LAST -> 22;
         case THIRD_LAST -> 44;
         case NOT_LAST -> 66;
         case ANY -> 88;
      };
   }

   // --- Dibujo ------------------------------------------------------------------------------------

   @Override
   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      int left = this.leftPos;
      int top = this.topPos;
      graphics.blit(TEXTURE, left, top, 0, 0, this.imageWidth, this.imageHeight, 256, 256);

      // Botón de plan, con el objeto que sale.
      ItemStack result = this.menu.displayResult(this.minecraft.player);
      boolean workable = this.menu.canWork();
      graphics.blit(TEXTURE, left + PLAN_X, top + PLAN_Y, 218, workable ? 0 : 18, 18, 18, 256, 256);
      if (result.isEmpty()) {
         graphics.blit(TEXTURE, left + PLAN_X + 1, top + PLAN_Y + 1, 236, 0, 16, 16, 256, 256);
      } else {
         graphics.renderItem(result, left + PLAN_X + 1, top + PLAN_Y + 1);
      }

      // Botón de soldar, apagado si no hay dos lingotes iguales al rojo.
      graphics.blit(TEXTURE, left + WELD_X, top + WELD_Y, 218, this.menu.canWeld() ? 0 : 18, 18, 18, 256, 256);
      graphics.blit(TEXTURE, left + WELD_X + 1, top + WELD_Y + 1, 236, 16, 16, 16, 256, 256);

      // Los ocho golpes.
      for (ForgeStep step : ForgeStep.VALUES) {
         graphics.blit(TEXTURE, left + buttonX(step), top + buttonY(step), 16, 16, iconX(step), ICON_Y, 16, 16, 256, 256);
      }

      // Punteros de la barra.
      int target = this.menu.target();
      if (target >= 0) {
         graphics.blit(TEXTURE, left + BAR_X + this.menu.work(), top + WORK_Y, 176, 0, 5, 5, 256, 256);
         graphics.blit(TEXTURE, left + BAR_X + target, top + TARGET_Y, 181, 0, 5, 5, 256, 256);
      }

      // Las reglas, con su marco teñido: verde si se cumple ahora mismo, naranja si no.
      List<ForgeRule> rules = this.menu.rules();
      ForgeHistory history = this.menu.history();
      for (int i = 0; i < rules.size(); i++) {
         ForgeRule rule = rules.get(i);
         int x = left + 61 + i * 19;
         graphics.blit(TEXTURE, x, top + 13, 16, 16, iconX(rule.type()), ICON_Y - 16, 16, 16, 256, 256);

         if (rule.matches(history)) {
            RenderSystem.setShaderColor(0.0F, 0.6F, 0.2F, 1.0F);
         } else {
            RenderSystem.setShaderColor(1.0F, 0.4F, 0.0F, 1.0F);
         }

         graphics.blit(TEXTURE, left + 59 + i * 19, top + 13, 198, orderY(rule.order()), 20, 22, 256, 256);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      // Los tres últimos golpes, del más reciente a la derecha.
      ForgeStep[] last = { history.last(), history.secondLast(), history.thirdLast() };
      for (int i = 0; i < last.length; i++) {
         if (last[i] != null) {
            graphics.blit(TEXTURE, left + 99 - i * 19, top + 34, 16, 16, iconX(last[i]), ICON_Y - 16, 16, 16, 256, 256);
         }
      }
   }

   @Override
   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
      super.renderLabels(graphics, mouseX, mouseY);

      // Lo único que no está en la pantalla de TFC: cuánto calor le queda a la pieza, porque aquí el
      // calor son golpes y no una barra de temperatura.
      if (this.menu.target() >= 0) {
         Component heat = Component.translatable("forja.anvil.charges", this.menu.charges());
         int color = this.menu.charges() > 0 ? 0x404040 : 0xAA0000;
         graphics.drawString(this.font, heat, this.imageWidth - 8 - this.font.width(heat), this.inventoryLabelY, color, false);
      }
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      renderBackground(graphics, mouseX, mouseY, partialTick);
      super.render(graphics, mouseX, mouseY, partialTick);
      renderTooltip(graphics, mouseX, mouseY);

      for (ForgeStep step : ForgeStep.VALUES) {
         if (isOver(mouseX, mouseY, buttonX(step), buttonY(step), 16, 16)) {
            graphics.renderTooltip(this.font, List.of(
               Component.translatable("forja.step." + step.key()),
               Component.translatable("forja.step.delta", step.delta() > 0 ? "+" + step.delta() : step.delta())
            ), Optional.empty(), mouseX, mouseY);
            return;
         }
      }

      List<ForgeRule> rules = this.menu.rules();
      for (int i = 0; i < rules.size(); i++) {
         if (isOver(mouseX, mouseY, 59 + i * 19, 13, 20, 22)) {
            ForgeRule rule = rules.get(i);
            graphics.renderTooltip(this.font, List.of(
               Component.translatable("forja.step." + rule.type().key()),
               Component.translatable("forja.order." + rule.order().key())
            ), Optional.empty(), mouseX, mouseY);
            return;
         }
      }

      if (isOver(mouseX, mouseY, WELD_X, WELD_Y, 18, 18)) {
         graphics.renderTooltip(this.font, List.of(
            Component.translatable("forja.anvil.weld"),
            Component.translatable(this.menu.canWeld() ? "forja.anvil.weld_ready" : "forja.anvil.weld_help")
         ), Optional.empty(), mouseX, mouseY);
         return;
      }

      if (isOver(mouseX, mouseY, PLAN_X, PLAN_Y, 18, 18)) {
         Component line = this.menu.target() < 0
            ? Component.translatable("forja.anvil.no_plan")
            : Component.translatable("forja.anvil.work", this.menu.work(), this.menu.target());
         List<Component> lines = this.menu.planCount() > 1
            ? List.of(line, Component.translatable("forja.anvil.plan", this.menu.planIndex() + 1, this.menu.planCount()))
            : List.of(line);
         graphics.renderTooltip(this.font, lines, Optional.empty(), mouseX, mouseY);
      }
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      for (ForgeStep step : ForgeStep.VALUES) {
         if (isOver((int)mouseX, (int)mouseY, buttonX(step), buttonY(step), 16, 16)) {
            if (this.menu.canWork()) {
               // El martillazo lo suena el yunque en el servidor, para que lo oiga todo el que esté cerca.
               PacketDistributor.sendToServer(new AnvilPayloads.Step(this.menu.pos(), step.ordinal()));
            }

            return true;
         }
      }

      if (isOver((int)mouseX, (int)mouseY, WELD_X, WELD_Y, 18, 18)) {
         PacketDistributor.sendToServer(new AnvilPayloads.Weld(this.menu.pos()));
         playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
         return true;
      }

      // El botón de plan abre la pantalla de planes, como en TFC. La lista la manda el servidor.
      if (this.menu.planCount() > 0 && isOver((int)mouseX, (int)mouseY, PLAN_X, PLAN_Y, 18, 18)) {
         PacketDistributor.sendToServer(new AnvilPayloads.RequestPlans(this.menu.pos()));
         playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.0F);
         return true;
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   private void playSound(net.minecraft.sounds.SoundEvent sound, float volume) {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound, 1.0F, volume)
         );
      }
   }

   /** Si el ratón está dentro de una zona dada en coordenadas del panel. */
   private boolean isOver(int mouseX, int mouseY, int x, int y, int width, int height) {
      int localX = mouseX - this.leftPos;
      int localY = mouseY - this.topPos;
      return localX >= x && localX < x + width && localY >= y && localY < y + height;
   }
}
