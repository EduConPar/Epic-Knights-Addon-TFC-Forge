package com.forja.compat.jewel;

import com.forja.jewel.JewelProgress;
import com.forja.jewel.JewelSpec;
import com.forja.jewel.JewelTier;
import io.redspace.ironsjewelry.core.data.JewelryData;
import io.redspace.ironsjewelry.core.data.MaterialDefinition;
import io.redspace.ironsjewelry.core.data.PartDefinition;
import io.redspace.ironsjewelry.core.data.PartIngredient;
import io.redspace.ironsjewelry.core.data.PatternDefinition;
import io.redspace.ironsjewelry.registry.DataAttachmentRegistry;
import io.redspace.ironsjewelry.registry.IronsJewelryRegistries;
import io.redspace.ironsjewelry.registry.IronsJewelryRegistries.Keys;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Lo único de la forja que habla con Iron's Jewelry.
 *
 * <p>Está apartado a propósito: sin ese mod instalado ninguna de estas clases existe, así que nadie de
 * fuera puede nombrar esta y todo lo que la llama pregunta antes si el mod está
 * ({@link #present()}).
 *
 * <p>Lo que hace es traducir en los dos sentidos. De sus datos a los nuestros: un patrón se convierte en
 * un {@link JewelSpec} con sus engarces y su tope de metal. Y de los nuestros a los suyos: una
 * {@link JewelProgress} terminada se convierte en la joya de verdad, con su patrón y su material en cada
 * parte, de modo que el mod la renderiza, la nombra y le calcula los bonos como si la hubiera hecho él.
 */
public final class Jewelry {
   private static Boolean loaded;
   /** Patrones de los que ya se ha avisado, para no repetir el aviso en cada consulta. */
   private static final java.util.Set<String> AVISADOS = java.util.concurrent.ConcurrentHashMap.newKeySet();

   /** Si Iron's Jewelry está puesto. Se pregunta una vez. */
   public static boolean present() {
      if (loaded == null) {
         loaded = net.neoforged.fml.ModList.get().isLoaded("irons_jewelry");
      }

      return loaded;
   }

   // --- De sus datos a los nuestros -------------------------------------------------------------

   /** Los patrones que este jugador se ha aprendido, traducidos. */
   public static List<JewelSpec> known(Player player) {
      List<JewelSpec> specs = new ArrayList<>();
      for (Holder<PatternDefinition> pattern : learned(player)) {
         Optional<JewelSpec> spec = spec(pattern);
         // Un patrón aprendido que la forja no sabe traducir es un fallo nuestro, no del jugador: se dice,
         // porque si no desaparece de la lista sin dejar rastro y parece que no lo tiene aprendido.
         if (spec.isEmpty()) {
            String id = pattern.unwrapKey().map(key -> key.location().toString()).orElse("?");
            // Una vez por patrón y no una vez por consulta: esto se pregunta muchas veces por segundo.
            if (AVISADOS.add(id)) {
               com.forja.Forja.LOGGER.warn("joyería: el patrón {} está aprendido pero la forja no lo entiende", id);
            }
         }

         spec.ifPresent(specs::add);
      }

      specs.sort(java.util.Comparator.comparing(JewelSpec::pattern));
      return specs;
   }

   /**
    * Los que se sabe: los aprendidos y los que vienen sabidos de serie.
    *
    * <p>Su lista de aprendidos **no incluye** los de serie ({@code unlockedByDefault}, que por defecto es
    * verdadero): esos no se aprenden nunca, se saben. Mirando solo la lista, el anillo de engarce —el básico,
    * que es de serie— no salía en el yunque a nadie.
    */
   private static List<Holder<PatternDefinition>> learned(Player player) {
      var data = player.getData(DataAttachmentRegistry.PLAYER_DATA);
      List<Holder<PatternDefinition>> known = new ArrayList<>();
      for (Holder.Reference<PatternDefinition> pattern : patterns(player.level().registryAccess())) {
         if (pattern.value().unlockedByDefault() || data.isLearned(pattern)) {
            known.add(pattern);
         }
      }

      return known;
   }

   /**
    * Un patrón como lo ve la forja.
    *
    * <p>La primera parte de la plantilla es el aro o la cadena —la que lleva el metal— y las demás son
    * los engarces. Eso es una convención de {@code tools/joyeria.py}, que escribe el aro con
    * {@code drawOrder} cero y cada engarce detrás.
    */
   public static Optional<JewelSpec> spec(Holder<PatternDefinition> pattern) {
      List<PartIngredient> parts = pattern.value().partTemplate();
      if (parts.size() < 2) {
         return Optional.empty();
      }

      Optional<JewelTier> cap = capOf(parts.get(0).part());
      if (cap.isEmpty()) {
         return Optional.empty();
      }

      boolean pendant = pattern.value().jewelryType().getCuriosSlotIdentifier()
         .map(slot -> !slot.equals("ring"))
         .orElse(false);
      return pattern.unwrapKey().map(key -> new JewelSpec(key.location().toString(), pendant, parts.size() - 1, cap.get()));
   }

   /** El tope de metal del aro, sacado de la etiqueta con la que se escribió. */
   private static Optional<JewelTier> capOf(Holder<PartDefinition> band) {
      return band.value().allowedMaterials()
         .flatMap(materials -> materials.unwrapKey().map(key -> key.location().toString()))
         .flatMap(JewelSpec::capOf);
   }

   /** El patrón de un id, si existe y está cargado. */
   public static Optional<Holder<PatternDefinition>> pattern(HolderLookup.Provider registries, String id) {
      return byId(registries, Keys.PATTERN_REGISTRY_KEY, id);
   }

   /**
    * Un elemento de uno de sus registros por su id.
    *
    * <p>Se pide por {@link HolderLookup.Provider} y no por {@code RegistryAccess} porque la pestaña de
    * creativo solo tiene lo primero, y todo lo que hace falta aquí es buscar.
    */
   private static <T> Optional<Holder<T>> byId(
      HolderLookup.Provider registries, ResourceKey<net.minecraft.core.Registry<T>> registry, String id
   ) {
      ResourceLocation key = ResourceLocation.tryParse(id);
      if (key == null) {
         return Optional.empty();
      }

      return registries.lookup(registry)
         .flatMap(lookup -> lookup.get(ResourceKey.create(registry, key)))
         .map(holder -> (Holder<T>)holder);
   }

   // --- Gemas ----------------------------------------------------------------------------------

   /**
    * La gema que es esta pila para el engarce número {@code socket} de este patrón, si le sirve.
    *
    * <p>Se recorre el registro de materiales buscando uno cuyo ingrediente acepte la pila y que además el
    * engarce admita. Lo segundo importa: hay engarces con la gema fija —el anillo de lágrima— y ahí no
    * vale cualquier piedra.
    */
   public static Optional<Holder<MaterialDefinition>> gemFor(
      HolderLookup.Provider registries, Holder<PatternDefinition> pattern, int socket, ItemStack stack
   ) {
      if (stack.isEmpty()) {
         return Optional.empty();
      }

      List<PartIngredient> parts = pattern.value().partTemplate();
      if (socket + 1 >= parts.size()) {
         return Optional.empty();
      }

      PartDefinition part = parts.get(socket + 1).part().value();
      for (Holder.Reference<MaterialDefinition> material : materials(registries)) {
         boolean matches = material.value().ingredient().map(ingredient -> ingredient.test(stack)).orElse(false);
         if (matches && part.canUseMaterial(material)) {
            return Optional.of(material);
         }
      }

      return Optional.empty();
   }

   /**
    * El material del metal del aro.
    *
    * <p>Se busca por su id y no por parecido de nombre: el lingote de diamante de la forja se llama
    * {@code forja:diamond_ingot} y no contiene la palabra {@code diamond} al final, así que compararlo por
    * texto fallaba justo en el escalón que más nos importa.
    */
   private static Optional<Holder<MaterialDefinition>> bandMaterial(
      HolderLookup.Provider registries, Holder<PatternDefinition> pattern, String metal
   ) {
      Optional<String> id = JewelTier.materialOf(metal);
      if (id.isEmpty()) {
         return Optional.empty();
      }

      PartDefinition band = pattern.value().partTemplate().get(0).part().value();
      return material(registries, id.get()).filter(band::canUseMaterial);
   }

   /**
    * Si esta pila es una gema de joyería.
    *
    * <p>Se comprueba contra el registro de materiales y su etiqueta {@code irons_jewelry:gem}, que es de
    * <b>materiales</b>. Antes miraba una etiqueta de objetos con ese mismo nombre y esa **no existe**, así
    * que ninguna piedra pasaba el filtro del hueco y había que ponerla donde no tocaba.
    */
   public static boolean isGem(HolderLookup.Provider registries, ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }

      for (Holder.Reference<MaterialDefinition> material : materials(registries)) {
         boolean matches = material.value().ingredient().map(ingredient -> ingredient.test(stack)).orElse(false);
         if (matches && material.is(GEM)) {
            return true;
         }
      }

      return false;
   }

   /** La etiqueta de gemas, la de verdad: va sobre el registro de materiales y no sobre los objetos. */
   private static final net.minecraft.tags.TagKey<MaterialDefinition> GEM =
      net.minecraft.tags.TagKey.create(Keys.MATERIAL_REGISTRY_KEY,
         ResourceLocation.fromNamespaceAndPath("irons_jewelry", "gem"));

   // --- De los nuestros a los suyos -------------------------------------------------------------

   /**
    * Cómo se ve una pieza a medias: el aro de su metal y las gemas que ya lleva, nada más.
    *
    * <p>Es lo que hace la mesa de Iron's Jewelry para su vista previa: {@link JewelryData#renderable} no
    * pide que estén todas las partes. Solo sirve para dibujar —no lleva bonos— y no se guarda en ninguna
    * pila: la pide su renderizador cada vez (ver {@code JewelryModelMixin}).
    */
   public static Optional<JewelryData> renderable(HolderLookup.Provider registries, JewelProgress progress) {
      Optional<Holder<PatternDefinition>> found = pattern(registries, progress.pattern());
      if (found.isEmpty()) {
         return Optional.empty();
      }

      Holder<PatternDefinition> pattern = found.get();
      List<PartIngredient> parts = pattern.value().partTemplate();
      Optional<Holder<MaterialDefinition>> band = bandMaterial(registries, pattern, progress.metal());
      if (parts.isEmpty() || band.isEmpty()) {
         return Optional.empty();
      }

      Map<Holder<PartDefinition>, Holder<MaterialDefinition>> materials = new LinkedHashMap<>();
      materials.put(parts.get(0).part(), band.get());
      for (int i = 0; i < progress.gems().size() && i + 1 < parts.size(); i++) {
         int part = i + 1;
         material(registries, progress.gems().get(i)).ifPresent(gem -> materials.put(parts.get(part).part(), gem));
      }

      return Optional.of(JewelryData.renderable(pattern, materials));
   }

   /**
    * Lo que se enseña de un plan de joya en la lista del yunque.
    *
    * <p>Si esta gema es la última, la joya de verdad que va a salir —su nombre, su dibujo y sus bonos—; si
    * le quedan engarces, la pieza a medias tal cual.
    */
   public static ItemStack preview(HolderLookup.Provider registries, ItemStack blank, String gem) {
      JewelProgress work = blank.get(com.forja.registry.ForjaComponents.JEWEL.get());
      if (work == null || gem == null) {
         return blank;
      }

      ItemStack jewel = finish(registries, work.with(gem, com.forja.forge.ForgeQuality.COMMON));
      return jewel.isEmpty() ? blank : jewel;
   }

   /**
    * La joya terminada: el objeto del patrón con su material en cada parte y la calidad de la forja
    * puesta encima.
    *
    * <p>Vacío si falta algo —el patrón ya no existe, una gema se quedó sin material—, y entonces el yunque
    * no la termina y deja al jugador su pieza a medias en la mano.
    */
   public static ItemStack finish(HolderLookup.Provider registries, JewelProgress progress) {
      Optional<Holder<PatternDefinition>> found = pattern(registries, progress.pattern());
      if (found.isEmpty()) {
         return ItemStack.EMPTY;
      }

      Holder<PatternDefinition> pattern = found.get();
      List<PartIngredient> parts = pattern.value().partTemplate();
      if (progress.gems().size() + 1 != parts.size()) {
         return ItemStack.EMPTY;
      }

      Map<Holder<PartDefinition>, Holder<MaterialDefinition>> materials = new LinkedHashMap<>();
      Optional<Holder<MaterialDefinition>> band = bandMaterial(registries, pattern, progress.metal());
      if (band.isEmpty()) {
         return ItemStack.EMPTY;
      }

      materials.put(parts.get(0).part(), band.get());
      for (int i = 0; i < progress.gems().size(); i++) {
         Optional<Holder<MaterialDefinition>> gem = material(registries, progress.gems().get(i));
         if (gem.isEmpty()) {
            return ItemStack.EMPTY;
         }

         materials.put(parts.get(i + 1).part(), gem.get());
      }

      ItemStack result = new ItemStack(pattern.value().jewelryType().item().value());
      JewelryData.set(result, new JewelryData(pattern, materials));
      return result;
   }

   private static Optional<Holder<MaterialDefinition>> material(HolderLookup.Provider registries, String id) {
      return byId(registries, Keys.MATERIAL_REGISTRY_KEY, id);
   }

   /** Todos sus materiales cargados. */
   private static List<Holder.Reference<MaterialDefinition>> materials(HolderLookup.Provider registries) {
      return registries.lookup(Keys.MATERIAL_REGISTRY_KEY)
         .map(lookup -> lookup.listElements().toList())
         .orElse(List.of());
   }

   /** El id del material de una gema, para guardarlo en la pieza a medias. */
   public static String idOf(Holder<MaterialDefinition> material) {
      return material.unwrapKey().map(key -> key.location().toString()).orElse("");
   }

   /** El metal del aro de una joya ya hecha, que es lo que decide cuánto rinde. */
   public static Optional<String> metalOf(ItemStack stack) {
      if (!JewelryData.has(stack)) {
         return Optional.empty();
      }

      JewelryData data = JewelryData.get(stack);
      List<PartIngredient> parts = data.pattern().value().partTemplate();
      if (parts.isEmpty()) {
         return Optional.empty();
      }

      Holder<MaterialDefinition> band = data.parts().get(parts.get(0).part());
      return band == null ? Optional.empty()
         : band.unwrapKey().map(key -> key.location().getPath());
   }

   // --- Para la pestaña de creativo ---------------------------------------------------------------

   /** Los patrones cargados, cada uno con su {@link JewelSpec} si nos sirve. */
   public static List<Holder.Reference<PatternDefinition>> patterns(HolderLookup.Provider registries) {
      return registries.lookup(Keys.PATTERN_REGISTRY_KEY)
         .map(lookup -> lookup.listElements().toList())
         .orElse(List.of());
   }

   /** El plano de un patrón: el papel al que se le da clic derecho para aprenderlo. */
   public static ItemStack planOf(Holder<PatternDefinition> pattern) {
      return io.redspace.ironsjewelry.item.PatternRecipeItem.of(pattern);
   }

   /** El libro de joyería, con los textos ya reescritos. */
   public static ItemStack guide() {
      return new ItemStack(io.redspace.ironsjewelry.registry.ItemRegistry.JEWELCRAFTING_GUIDE.get());
   }

   /**
    * Una joya de muestra: este patrón, este metal y esta calidad, con todos sus engarces llenos de la misma
    * gema.
    *
    * <p>Se construye por el mismo camino que la del yunque —{@link #finish}—, así que si sale bien en la
    * pestaña es que ese camino funciona. Vacío si la gema no le sirve a algún engarce, que es lo que pasa con
    * las piezas de gema fija.
    */
   public static ItemStack sample(
      HolderLookup.Provider registries, String pattern, String metal, String gem, com.forja.forge.ForgeQuality quality
   ) {
      Optional<Holder<PatternDefinition>> found = pattern(registries, pattern);
      if (found.isEmpty()) {
         return ItemStack.EMPTY;
      }

      Optional<JewelSpec> spec = spec(found.get());
      if (spec.isEmpty()) {
         return ItemStack.EMPTY;
      }

      JewelProgress work = JewelProgress.start(pattern, metal);
      for (int i = 0; i < spec.get().sockets(); i++) {
         work = work.with(gem, quality);
      }

      ItemStack jewel = finish(registries, work);
      if (!jewel.isEmpty()) {
         jewel.set(com.forja.registry.ForjaComponents.QUALITY.get(), quality.key());
      }

      return jewel;
   }

   private Jewelry() {
   }
}
