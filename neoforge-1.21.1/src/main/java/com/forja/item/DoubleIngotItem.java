package com.forja.item;

import com.forja.metal.ForgeMetal;
import net.minecraft.world.item.Item;

/** Un lingote doble: dos lingotes soldados en el yunque, para las armas grandes. */
public class DoubleIngotItem extends Item {
   private final ForgeMetal metal;

   public DoubleIngotItem(ForgeMetal metal, Properties properties) {
      super(properties);
      this.metal = metal;
   }

   public ForgeMetal metal() {
      return this.metal;
   }
}
