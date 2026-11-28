package com.forja.jewel;

import com.forja.forge.ForgeOrder;
import com.forja.forge.ForgeRule;
import com.forja.forge.ForgeStep;
import java.util.List;

/**
 * Las reglas de forjar una joya, que son las de una pieza pequeña y no las de una hoja.
 *
 * <p>La primera gema es la que cuesta: con ella se le da forma al aro o a la cadena y se abre el
 * engarce, tres reglas como en cualquier arma. Las siguientes ya solo abren y cierran un engarce sobre
 * una pieza hecha, así que llevan dos: **doblar y remachar**. Eso es lo que hace que un anillo de tres
 * gemas no sea tres anillos de trabajo, sino uno y dos remates.
 *
 * <p>El punzón está en todas porque es la herramienta del engarce: es el agujero donde entra la piedra.
 */
public enum JewelForm {
   /** El aro de un anillo: se dobla, se estira y se perfora. */
   RING(rule(ForgeStep.BEND, ForgeOrder.THIRD_LAST), rule(ForgeStep.DRAW, ForgeOrder.SECOND_LAST),
      rule(ForgeStep.PUNCH, ForgeOrder.LAST)),
   /** La cadena de un colgante: primero se estira, que es lo que la hace cadena. */
   PENDANT(rule(ForgeStep.DRAW, ForgeOrder.THIRD_LAST), rule(ForgeStep.BEND, ForgeOrder.SECOND_LAST),
      rule(ForgeStep.PUNCH, ForgeOrder.LAST)),
   /** Un engarce más sobre una pieza ya hecha: se abre y se remacha. */
   SETTING(rule(ForgeStep.PUNCH, ForgeOrder.NOT_LAST), rule(ForgeStep.HIT_LIGHT, ForgeOrder.LAST));

   private final List<ForgeRule> rules;

   JewelForm(ForgeRule... rules) {
      this.rules = List.of(rules);
   }

   public List<ForgeRule> rules() {
      return this.rules;
   }

   /**
    * La forma que toca para el engarce número {@code filled} de esta pieza.
    *
    * @param filled  engarces ya puestos: 0 es el primero, el que da forma a la pieza
    * @param pendant si es colgante; si no, anillo
    */
   public static JewelForm of(int filled, boolean pendant) {
      if (filled > 0) {
         return SETTING;
      }

      return pendant ? PENDANT : RING;
   }

   private static ForgeRule rule(ForgeStep step, ForgeOrder order) {
      return new ForgeRule(step, order);
   }
}
