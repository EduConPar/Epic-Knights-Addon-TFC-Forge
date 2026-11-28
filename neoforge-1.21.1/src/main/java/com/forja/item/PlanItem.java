package com.forja.item;

import com.forja.metal.HeadType;
import com.forja.registry.ForjaComponents;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Un plano de forja: el papel que le dice a la máquina qué cabeza tiene que hacer.
 *
 * <p>Es a esta línea lo que la plantilla a la impresora de Enchantment Industry: dice *qué* se hace, no
 * *cómo de bueno* sale. La calidad la pone el calor que tenga la basin debajo.
 *
 * <p>Se saca copiando una cabeza forjada a mano, así que para automatizar algo primero hay que haberlo
 * hecho uno mismo.
 */
public class PlanItem extends Item {
   public PlanItem(Properties properties) {
      super(properties);
   }

   /** La cabeza que describe este plano. */
   public static Optional<HeadType> head(ItemStack stack) {
      String key = stack.get(ForjaComponents.PLAN.get());
      if (key == null) {
         return Optional.empty();
      }

      String wanted = key.toLowerCase(Locale.ROOT);
      return Stream.of(HeadType.values()).filter(type -> type.key().equals(wanted)).findFirst();
   }

   /** Un plano de esta cabeza. */
   public static ItemStack of(Item plan, HeadType type) {
      ItemStack stack = new ItemStack(plan);
      stack.set(ForjaComponents.PLAN.get(), type.key());
      return stack;
   }

   /** «Plano: hoja de espada corta». */
   @Override
   public Component getName(ItemStack stack) {
      return head(stack)
         .<Component>map(type -> Component.translatable("forja.plan.name", Component.translatable("item.forja." + type.key() + "_head")))
         .orElseGet(() -> super.getName(stack));
   }
}
