package com.forja.compat.jei;

import com.forja.Forja;
import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
import com.forja.registry.ForjaComponents;
import com.forja.item.PlanItem;
import com.forja.registry.ForjaItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Lo que este mod le cuenta a JEI.
 *
 * <p>Hace falta porque el yunque no tiene recetas de verdad: lo que puede forjarse se calcula mirando lo
 * que hay puesto encima. Sin esto, un jugador que pulsa sobre una espada de netherita ve solo la vía de
 * Create y no se entera de que también sale del yunque; y las cabezas aparecerían una sola vez, sin
 * metal, en vez de una por metal.
 */
@JeiPlugin
public class ForjaJei implements IModPlugin {
   private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "jei");
   /** La tabla que este mod trae dentro; se lee aquí porque los datapacks no están cargados aún. */
   private static final String TABLE = "/data/forja/forja_refuerzos/generados.json";

   @Override
   public ResourceLocation getPluginUid() {
      return UID;
   }

   /** Una cabeza de hierro y una de oro son objetos distintos para JEI, y un plano de daga y uno de pica también. */
   @Override
   public void registerItemSubtypes(ISubtypeRegistration registration) {
      for (var head : ForjaItems.HEADS.values()) {
         registration.registerSubtypeInterpreter(head.get(), (IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> {
            String metal = stack.get(ForjaComponents.METAL.get());
            return metal == null ? "" : metal;
         });
      }

      registration.registerSubtypeInterpreter(ForjaItems.PLAN.get(), (IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> {
         String plan = stack.get(ForjaComponents.PLAN.get());
         return plan == null ? "" : plan;
      });
   }

   @Override
   public void registerCategories(IRecipeCategoryRegistration registration) {
      registration.addRecipeCategories(new AnvilCategory(registration.getJeiHelpers().getGuiHelper()));
   }

   @Override
   public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
      registration.addRecipeCatalyst(ForjaItems.ANVIL.get(), AnvilCategory.TYPE);
      registration.addRecipeCatalyst(ForjaItems.HAMMER.get(), AnvilCategory.TYPE);
   }

   @Override
   public void registerRecipes(IRecipeRegistration registration) {
      List<AnvilRecipe> recipes = new ArrayList<>();
      welds(recipes);
      heads(recipes);
      int reinforced = reinforcements(recipes);
      registration.addRecipes(AnvilCategory.TYPE, recipes);
      Forja.LOGGER.debug("JEI: {} fichas del yunque, {} de ellas refuerzos", recipes.size(), reinforced);

      plans(registration);
      info(registration);
   }

   // --- Las fichas del yunque -------------------------------------------------------------------

   /** Soldar dos lingotes en uno doble, que es lo que piden las armas grandes. */
   private static void welds(List<AnvilRecipe> recipes) {
      for (ForgeMetal metal : ForgeMetal.values()) {
         ForjaItems.doubleIngot(metal).ifPresent(doubled -> recipes.add(new AnvilRecipe(
            List.of(Ingredient.of(ingot(metal)), Ingredient.of(ingot(metal))),
            List.of(hot(ingot(metal)), hot(ingot(metal))),
            new ItemStack(doubled),
            Component.translatable("forja.jei.soldar")
         )));
      }
   }

   /** El mismo objeto pero al rojo: es como hay que ponerlo en el yunque, y así se enseña. */
   private static ItemStack hot(Item item) {
      ItemStack stack = new ItemStack(item);
      stack.set(ForjaComponents.HEAT.get(), com.forja.block.HearthBlockEntity.CHARGES_MAX);
      return stack;
   }

   /** Cada cabeza, en cada metal que la tenga. */
   private static void heads(List<AnvilRecipe> recipes) {
      for (HeadType head : HeadType.values()) {
         for (ForgeMetal metal : ForgeMetal.values()) {
            if (!metal.makesHeads() || head.weapon(metal).isEmpty()) {
               continue;
            }

            Item raw = head.ingots() > 1
               ? ForjaItems.doubleIngot(metal).orElse(ingot(metal))
               : ingot(metal);

            ItemStack result = new ItemStack(ForjaItems.head(head));
            result.set(ForjaComponents.METAL.get(), metal.key());
            recipes.add(new AnvilRecipe(List.of(Ingredient.of(raw)), List.of(hot(raw)), result,
               Component.translatable("forja.jei.cabeza")));
         }
      }
   }

   /** Reforzar a netherita: cada pieza de diamante que el yunque sabe convertir. */
   private static int reinforcements(List<AnvilRecipe> recipes) {
      int added = 0;
      try (InputStream stream = ForjaJei.class.getResourceAsStream(TABLE)) {
         if (stream == null) {
            return 0;
         }

         JsonObject table = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
            .getAsJsonObject().getAsJsonObject("refuerzos");
         for (var entry : table.entrySet()) {
            Item result = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.getValue().getAsString()));
            if (result == Items.AIR) {
               continue;
            }

            Ingredient piece = entry.getKey().startsWith("#")
               ? Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(entry.getKey().substring(1))))
               : Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.getKey())));

            recipes.add(new AnvilRecipe(
               List.of(piece, Ingredient.of(Items.NETHERITE_INGOT)),
               List.of(ItemStack.EMPTY, hot(Items.NETHERITE_INGOT)),
               new ItemStack(result),
               Component.translatable("forja.jei.refuerzo")
            ));
            added++;
         }
      } catch (Exception e) {
         Forja.LOGGER.warn("No se pudo leer la tabla de refuerzos para JEI", e);
      }

      return added;
   }

   /**
    * Los planos, escritos como recetas de mesa corrientes solo para enseñarlos.
    *
    * <p>La de verdad es una receta especial —vale cualquier cabeza y devuelve la que pongas—, y JEI no
    * sabe dibujar esas. Así que aquí se le da una por cabeza, que es lo que un jugador necesita ver.
    */
   private static void plans(IRecipeRegistration registration) {
      List<RecipeHolder<CraftingRecipe>> shown = new ArrayList<>();
      for (HeadType head : HeadType.values()) {
         ItemStack sample = new ItemStack(ForjaItems.head(head));
         sample.set(ForjaComponents.METAL.get(), ForgeMetal.IRON.key());

         NonNullList<Ingredient> inputs = NonNullList.create();
         inputs.add(Ingredient.of(Items.PAPER));
         inputs.add(Ingredient.of(sample));

         CraftingRecipe recipe = new ShapelessRecipe("", CraftingBookCategory.MISC,
            PlanItem.of(ForjaItems.PLAN.get(), head), inputs);
         shown.add(new RecipeHolder<>(
            ResourceLocation.fromNamespaceAndPath(Forja.MOD_ID, "jei/plano_" + head.key()), recipe));
      }

      registration.addRecipes(RecipeTypes.CRAFTING, shown);
   }

   // --- Las explicaciones -----------------------------------------------------------------------

   private static void info(IRecipeRegistration registration) {
      registration.addIngredientInfo(Items.NETHERITE_INGOT, Component.translatable("forja.jei.info.netherita"));
      registration.addIngredientInfo(Items.NETHERITE_SCRAP, Component.translatable("forja.jei.info.escoria"));
      registration.addIngredientInfo(ForjaItems.ANVIL.get(), Component.translatable("forja.jei.info.yunque"));
      registration.addIngredientInfo(ForjaItems.HEARTH.get(), Component.translatable("forja.jei.info.fragua"));
      registration.addIngredientInfo(ForjaItems.FORGE_OIL.get(), Component.translatable("forja.jei.info.aceite"));
      registration.addIngredientInfo(ForjaItems.FORGE_EMBER.get(), Component.translatable("forja.jei.info.brasa"));
      registration.addIngredientInfo(ForjaItems.PLAN.get(), Component.translatable("forja.jei.info.plano"));

      // La misma explicación de la netherita, colgada de cada pieza que sale reforzada: es donde el
      // jugador va a mirar, no en el lingote.
      List<ItemStack> reinforced = new ArrayList<>();
      try (InputStream stream = ForjaJei.class.getResourceAsStream(TABLE)) {
         if (stream != null) {
            JsonObject table = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
               .getAsJsonObject().getAsJsonObject("refuerzos");
            for (var entry : table.entrySet()) {
               Item result = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.getValue().getAsString()));
               if (result != Items.AIR) {
                  reinforced.add(new ItemStack(result));
               }
            }
         }
      } catch (Exception e) {
         Forja.LOGGER.warn("No se pudo colgar la explicación de la netherita", e);
      }

      if (!reinforced.isEmpty()) {
         registration.addItemStackInfo(reinforced, Component.translatable("forja.jei.info.netherita"));
      }
   }

   /** El lingote con el que se trabaja cada metal. */
   private static Item ingot(ForgeMetal metal) {
      return switch (metal) {
         case IRON -> Items.IRON_INGOT;
         case GOLD -> Items.GOLD_INGOT;
         case DIAMOND -> ForjaItems.DIAMOND_INGOT.get();
         case NETHERITE -> Items.NETHERITE_INGOT;
      };
   }
}
