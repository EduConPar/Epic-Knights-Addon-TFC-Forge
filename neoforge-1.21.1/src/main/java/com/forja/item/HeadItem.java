package com.forja.item;

import com.forja.metal.ForgeMetal;
import com.forja.metal.HeadType;
import com.forja.registry.ForjaComponents;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * La cabeza de un arma, recién salida del yunque. Con una empuñadura (o dos, si es de asta) se monta el
 * arma en la mesa, y el arma hereda su calidad.
 *
 * <p>Hay un objeto por arma, no por arma y metal: el metal va en un componente, y la textura, en gris,
 * se tiñe con su color. Así son veintiséis objetos en vez de ciento y pico.
 */
public class HeadItem extends Item {
   private final HeadType type;

   public HeadItem(HeadType type, Properties properties) {
      super(properties);
      this.type = type;
   }

   public HeadType type() {
      return this.type;
   }

   public static Optional<ForgeMetal> metal(ItemStack stack) {
      return ForgeMetal.of(stack.get(ForjaComponents.METAL.get()));
   }

   /** «Cabeza de pica de hierro»: el nombre del objeto con su metal detrás. */
   @Override
   public Component getName(ItemStack stack) {
      return metal(stack)
         .<Component>map(metal -> Component.translatable(
            "forja.head.name", super.getName(stack), Component.translatable("forja.metal." + metal.key())
         ))
         .orElseGet(() -> super.getName(stack));
   }
}
