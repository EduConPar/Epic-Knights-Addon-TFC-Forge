package com.forja.forge;

import java.util.ArrayList;
import java.util.List;

/**
 * Una de las condiciones que pide una receta: «un golpe de martillo el último», «doblar el
 * antepenúltimo».
 *
 * <p>Los tres golpes de martillo cuentan como el mismo para las reglas: una regla de golpe la cumple
 * el ligero, el medio o el fuerte. Eso es lo que deja elegir cuánto bajas mientras cumples la forma.
 *
 * @param type  el golpe que pide; si es de martillo se escribe {@link ForgeStep#HIT_LIGHT}
 * @param order dónde tiene que caer
 */
public record ForgeRule(ForgeStep type, ForgeOrder order) {

   /** Si la historia de la pieza cumple esta regla. */
   public boolean matches(ForgeHistory history) {
      return switch (this.order) {
         case ANY -> matches(history.last()) || matches(history.secondLast()) || matches(history.thirdLast());
         case NOT_LAST -> matches(history.secondLast()) || matches(history.thirdLast());
         case LAST -> matches(history.last());
         case SECOND_LAST -> matches(history.secondLast());
         case THIRD_LAST -> matches(history.thirdLast());
      };
   }

   private boolean matches(ForgeStep step) {
      return this.type.isHit() ? step != null && step.isHit() : this.type == step;
   }

   /** Si todas las reglas de una receta se cumplen. */
   public static boolean allMatch(List<ForgeRule> rules, ForgeHistory history) {
      return rules.stream().allMatch(rule -> rule.matches(history));
   }

   /**
    * Golpes mínimos para terminar una pieza: llegar al objetivo <b>y</b> cumplir las reglas.
    *
    * <p>Las reglas que fijan posición ocupan su hueco de los tres últimos golpes; las que no
    * («en cualquiera», «no el último») se colocan en el primer hueco libre, reaprovechando el de
    * una regla del mismo golpe si ya estaba puesto. Lo que esos golpes mueven se descuenta del
    * objetivo, y el resto del camino es el mínimo de toda la vida.
    *
    * <p>Con los golpes de martillo hay una vuelta más: la regla dice «martillo», pero puedes usar el
    * medio o el fuerte, que valen dos y tres ligeros. Por eso se prueba a convertir cada martillo
    * obligatorio en uno más gordo y se tira por el camino que salga más corto.
    */
   public static int minimumSteps(int target, List<ForgeRule> rules) {
      ForgeRule[] slots = new ForgeRule[3];
      List<ForgeRule> loose = new ArrayList<>();

      for (ForgeRule rule : rules) {
         switch (rule.order()) {
            case LAST -> slots[0] = rule;
            case SECOND_LAST -> slots[1] = rule;
            case THIRD_LAST -> slots[2] = rule;
            default -> loose.add(rule);
         }
      }

      for (ForgeRule rule : loose) {
         boolean placed = false;
         for (int i = 2; i >= 0 && !placed; i--) {
            // «No el último» no puede caer en el hueco del último, aunque el golpe coincida.
            boolean reusable = slots[i] != null && slots[i].type() == rule.type()
               && (rule.order() == ForgeOrder.ANY || i > 0);
            if (reusable) {
               placed = true;
            }
         }

         for (int i = 2; i >= 0 && !placed; i--) {
            if (slots[i] == null && (rule.order() == ForgeOrder.ANY || i > 0)) {
               slots[i] = rule;
               placed = true;
            }
         }
      }

      int required = 0;
      int hits = 0;
      int remaining = target;
      for (ForgeRule rule : slots) {
         if (rule != null) {
            required++;
            remaining -= rule.type().delta();
            if (rule.type().isHit()) {
               hits++;
            }
         }
      }

      int minimum = ForgeStep.minimumSteps(remaining);
      for (int extra = 0; extra < hits * 2; extra++) {
         remaining -= ForgeStep.HIT_LIGHT.delta();
         minimum = Math.min(minimum, ForgeStep.minimumSteps(remaining));
      }

      return minimum == Integer.MAX_VALUE ? Integer.MAX_VALUE : required + minimum;
   }
}
