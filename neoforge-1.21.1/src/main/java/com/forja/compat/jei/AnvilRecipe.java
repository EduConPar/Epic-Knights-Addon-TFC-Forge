package com.forja.compat.jei;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Una entrada del yunque tal y como la enseña JEI.
 *
 * <p>El yunque no trabaja con recetas de datapack: lo que puede hacer lo calcula el mod a partir de lo
 * que tiene encima. Eso está muy bien para jugar y fatal para enterarse, así que aquí se escribe cada
 * posibilidad como una ficha.
 *
 * <p>Lo que entra son ingredientes y no objetos sueltos porque algunas piezas vienen de una etiqueta
 * —la armadura de mago de Iron's Spells, por ejemplo—, y las etiquetas no están resueltas cuando JEI
 * arranca; así se resuelven solas al dibujarlas.
 *
 * @param inputs lo que hay que poner en el yunque
 * @param glow   los mismos, en su versión al rojo, para pintarles el brillo encima; vacío si no aplica
 * @param output lo que sale
 * @param note   la línea de abajo, corta: lo largo se cuenta en el ponder de la fragua
 */
public record AnvilRecipe(List<Ingredient> inputs, List<ItemStack> glow, ItemStack output, Component note) {
}
