package com.forja.metal;

import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;

/**
 * Reforzar con netherita cualquier pieza de diamante: armas, armaduras y herramientas, de Minecraft o de
 * cualquier mod.
 *
 * <p>No hace falta una lista: el equivalente de netherita de una pieza de diamante se llama igual
 * cambiando la palabra ({@code diamond_chestplate} → {@code netherite_chestplate}), en el mismo mod. Si
 * existe, se puede reforzar. Solo vale para equipo —lo que se desgasta—: si no, un bloque de diamante se
 * convertiría en uno de netherita, que vale nueve lingotes, por uno solo.
 *
 * <p>Las reglas del yunque salen de la pieza equivalente de TerraFirmaCraft: el peto se forja como su
 * peto, el pico como su cabeza de pico.
 */
public final class Reinforcement {

   /**
    * La versión de netherita de una pieza de diamante, si la hay. Primero se mira la tabla sacada de las
    * recetas de mesa de herrería (ver {@link com.forja.plan.ReinforcementTable}); si no está, se prueba a
    * cambiar la palabra en el nombre, y ahí solo vale el equipo.
    */
   public static Optional<Item> netheriteOf(Item diamond) {
      Optional<Item> known = com.forja.plan.ReinforcementTable.of(diamond);
      if (known.isPresent()) {
         return known;
      }

      ResourceLocation key = BuiltInRegistries.ITEM.getKey(diamond);
      if (!key.getPath().contains("diamond") || !new ItemStack(diamond).isDamageableItem()) {
         return Optional.empty();
      }

      Item netherite = BuiltInRegistries.ITEM.get(key.withPath(key.getPath().replaceFirst("diamond", "netherite")));
      if (netherite == Items.AIR || !new ItemStack(netherite).isDamageableItem()) {
         return Optional.empty();
      }

      return Optional.of(netherite);
   }

   /** Las reglas para reforzar esta pieza. */
   public static List<ForgeRule> rulesFor(Item item) {
      Optional<HeadType.Pair> weapon = HeadType.ofWeapon(item);
      if (weapon.isPresent()) {
         return weapon.get().type().form().rules();
      }

      if (item instanceof ArmorItem armor) {
         return switch (armor.getType()) {
            case HELMET -> List.of(rule(ForgeStep.BEND, ForgeOrder.THIRD_LAST), rule(ForgeStep.BEND, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST));
            case CHESTPLATE, BODY -> List.of(rule(ForgeStep.UPSET, ForgeOrder.THIRD_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.SECOND_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST));
            case LEGGINGS -> List.of(rule(ForgeStep.BEND, ForgeOrder.ANY), rule(ForgeStep.DRAW, ForgeOrder.ANY), rule(ForgeStep.HIT_LIGHT, ForgeOrder.ANY));
            case BOOTS -> List.of(rule(ForgeStep.SHRINK, ForgeOrder.THIRD_LAST), rule(ForgeStep.BEND, ForgeOrder.SECOND_LAST), rule(ForgeStep.BEND, ForgeOrder.LAST));
         };
      }

      if (item instanceof PickaxeItem) {
         return List.of(rule(ForgeStep.BEND, ForgeOrder.NOT_LAST), rule(ForgeStep.DRAW, ForgeOrder.NOT_LAST), rule(ForgeStep.PUNCH, ForgeOrder.LAST));
      }

      if (item instanceof ShovelItem) {
         return List.of(rule(ForgeStep.HIT_LIGHT, ForgeOrder.NOT_LAST), rule(ForgeStep.PUNCH, ForgeOrder.LAST));
      }

      if (item instanceof AxeItem) {
         return HeadType.Form.AXE.rules();
      }

      if (item instanceof HoeItem) {
         return List.of(rule(ForgeStep.BEND, ForgeOrder.NOT_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.NOT_LAST), rule(ForgeStep.PUNCH, ForgeOrder.LAST));
      }

      // Espadas y lo que no se sepa qué es: como una hoja de espada.
      return HeadType.Form.SWORD.rules();
   }

   private static ForgeRule rule(ForgeStep step, ForgeOrder order) {
      return new ForgeRule(step, order);
   }

   private Reinforcement() {
   }
}
