package com.forja.compat.jei;

import com.forja.Forja;
import com.forja.client.HotDecorator;
import com.forja.registry.ForjaItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * La pestaña del yunque de forja en JEI.
 *
 * <p>Los lingotes que entran se enseñan **al rojo**, con su brillo pintado encima, porque fríos no
 * sirven de nada y es lo primero que hay que saber. JEI no dibuja los adornos de objeto de NeoForge, así
 * que el brillo se pinta aquí a mano con el mismo dibujante que lo pinta en el inventario.
 *
 * <p>Al lado va la fragua: pulsando sobre ella se llega a su explicación y a su ponder, que es donde se
 * cuenta con calma lo de la lava y la chimenea.
 */
public class AnvilCategory implements IRecipeCategory<AnvilRecipe> {
   public static final RecipeType<AnvilRecipe> TYPE =
      RecipeType.create(Forja.MOD_ID, "yunque", AnvilRecipe.class);

   private static final int WIDTH = 150;
   private static final int HEIGHT = 44;
   private static final int SLOT_Y = 6;
   private static final int FIRST_SLOT = 4;
   private static final int SLOT_STEP = 20;
   private static final int HEARTH_X = 52;
   private static final int HAMMER_X = 74;
   private static final int ARROW_X = 98;
   private static final int OUTPUT_X = 126;

   private final IDrawable icon;
   private final IDrawable arrow;
   private final HotDecorator glow = new HotDecorator();

   public AnvilCategory(IGuiHelper helper) {
      this.icon = helper.createDrawableItemStack(new ItemStack(ForjaItems.ANVIL.get()));
      this.arrow = helper.getRecipeArrow();
   }

   @Override
   public RecipeType<AnvilRecipe> getRecipeType() {
      return TYPE;
   }

   @Override
   public Component getTitle() {
      return Component.translatable("forja.jei.yunque");
   }

   @Override
   public int getWidth() {
      return WIDTH;
   }

   @Override
   public int getHeight() {
      return HEIGHT;
   }

   @Override
   public IDrawable getIcon() {
      return this.icon;
   }

   @Override
   public void setRecipe(IRecipeLayoutBuilder builder, AnvilRecipe recipe, IFocusGroup focuses) {
      int x = FIRST_SLOT;
      for (var input : recipe.inputs()) {
         builder.addSlot(RecipeIngredientRole.INPUT, x, SLOT_Y).addIngredients(input).setStandardSlotBackground();
         x += SLOT_STEP;
      }

      builder.addSlot(RecipeIngredientRole.CATALYST, HEARTH_X, SLOT_Y)
         .addItemStack(new ItemStack(ForjaItems.HEARTH.get())).setStandardSlotBackground();
      builder.addSlot(RecipeIngredientRole.CATALYST, HAMMER_X, SLOT_Y)
         .addItemStack(new ItemStack(ForjaItems.HAMMER.get())).setStandardSlotBackground();
      builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, SLOT_Y)
         .addItemStack(recipe.output()).setOutputSlotBackground();
   }

   @Override
   public void draw(AnvilRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
      this.arrow.draw(graphics, ARROW_X, SLOT_Y + 1);

      // El brillo del metal al rojo, encima de cada lingote que entra.
      var font = Minecraft.getInstance().font;
      for (int i = 0; i < recipe.glow().size(); i++) {
         ItemStack hot = recipe.glow().get(i);
         if (!hot.isEmpty()) {
            this.glow.render(graphics, font, hot, FIRST_SLOT + i * SLOT_STEP, SLOT_Y);
         }
      }

      graphics.drawWordWrap(font, recipe.note(), FIRST_SLOT, SLOT_Y + 22, WIDTH - 8, 0x555555);
   }
}
