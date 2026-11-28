# Jars solo para compilar

Nada de esto va dentro del jar del mod ni hace falta para jugar: el mod arranca igual sin Create, sin JEI
y sin Iron's Jewelry. Están aquí porque hay cosas que no se pueden escribir a ciegas —el modelo del blaze
negro, las escenas de ponder, la pestaña de JEI y la joya que hay que construir con el patrón y el material
de cada parte— y porque compilando contra ellos, el día que uno renombre algo se rompe la compilación en vez
de romperse en silencio dentro del juego.

De dónde salen:

- `create-*.jar`, `jei-*.jar`, `irons_jewelry-*.jar` y `curios-*.jar`: de la carpeta de mods del pack, tal
  cual. Curios hace falta porque la firma del método de Iron's Jewelry que se escala lleva su
  `SlotContext`, y Mixin compara el descriptor exacto: puesto como `Object` no aplica.
- `flywheel-*.jar`, `ponder-*.jar` (que trae catnip) y `Registrate-*.jar`: van dentro del jar de Create,
  en `META-INF/jarjar/`. Se sacan con `unzip -j create-*.jar "META-INF/jarjar/*.jar" -d libs`.

Al subir de versión cualquiera de ellos hay que volver a copiarlos.
