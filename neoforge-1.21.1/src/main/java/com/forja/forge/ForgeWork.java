package com.forja.forge;

import java.util.List;

/**
 * Una pieza a medio forjar: por dónde va la barra, qué golpes lleva y cuántos van en total.
 *
 * <p>Es un valor inmutable a propósito. Cada golpe devuelve una pieza nueva, así que el estado no se
 * puede corromper a medias y las pruebas son una línea.
 *
 * @param work    dónde está la barra, de 0 a {@link ForgeStep#LIMIT} - 1
 * @param history los tres últimos golpes
 * @param taken   golpes dados desde que se empezó, para medir la calidad
 */
public record ForgeWork(int work, ForgeHistory history, int taken) {
   public static final ForgeWork START = new ForgeWork(0, ForgeHistory.EMPTY, 0);

   /** La pieza después de un golpe. La barra no se sale: se queda pegada a los topes. */
   public ForgeWork apply(ForgeStep step) {
      int next = Math.max(0, Math.min(ForgeStep.LIMIT - 1, this.work + step.delta()));
      return new ForgeWork(next, this.history.push(step), this.taken + 1);
   }

   /**
    * Si la pieza está terminada: la barra en el objetivo —con la holgura que se le dé— y todas las
    * reglas cumplidas.
    */
   public boolean isComplete(int target, List<ForgeRule> rules, int tolerance) {
      return Math.abs(this.work - target) <= Math.max(0, tolerance) && ForgeRule.allMatch(rules, this.history);
   }

   /** La calidad que sacaría la pieza si se terminase ahora mismo. */
   public ForgeQuality quality(int target, List<ForgeRule> rules) {
      return ForgeQuality.of(this.taken, ForgeRule.minimumSteps(target, rules));
   }
}
