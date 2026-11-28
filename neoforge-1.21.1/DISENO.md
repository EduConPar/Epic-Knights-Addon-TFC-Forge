# Forja — diseño

Forjar a martillo las armas de Epic Knights y Epic Fight, con el minijuego del yunque de
TerraFirmaCraft, sobre un mundo normal y sin su conversión total.

## La cadena

1. **Horno.** El lingote sale como siempre. Solo materiales de Minecraft: hierro, oro, diamante y
   netherita. El lingote de diamante es propio: diamante + lingote de hierro en la mesa.
2. **Fragua.** Pone el lingote al rojo, que aquí son *golpes de calor*. **Siempre necesita lava
   debajo.** Sola calienta al nivel 1 (18 golpes); con una **chimenea de ladrillos** de 3 de alto, al
   nivel 2 (30); de 6, al nivel 3 (40), el único que pone al rojo la netherita. La chimenea es una
   columna hueca justo encima de la fragua rodeada de ladrillos por los cuatro lados; en la fila de la
   fragua, ladrillos a los lados y detrás, con el frente libre. La altura se cuenta desde esa fila.
   El hierro y el oro valen con cualquier nivel, el diamante pide el 2 y la netherita el 3.
3. **Yunque.** El lingote al rojo se convierte en la **cabeza** de un arma. Las armas grandes (mandobles,
   mazas y martillos pesados, alabardas y hacha de Lochaber) piden un **lingote doble**, que se suelda en
   el mismo yunque juntando dos lingotes al rojo.
4. **Mesa.** Cabeza + una empuñadura de Epic Knights (palo con tira de cuero) = el arma. Las de asta
   —picas, lanzas, alabardas, bisarma, ranseur, martillo de Lucerna— llevan dos. El arma hereda la
   calidad de la cabeza.

**Netherita**: no hace cabezas; **refuerza**. Cualquier pieza de diamante —armas, armaduras y
herramientas, de Minecraft o de cualquier mod— va al hueco principal del yunque, un lingote de netherita
al rojo (fragua con chimenea de 6) al segundo, y se forja otra vez. Sale la pieza de netherita con sus
encantamientos y con la calidad **de este forjado**: reforzar puede mejorarla o estropearla. Las reglas
salen de la pieza de TFC equivalente (peto, casco, grebas, botas, cabeza de pico, de pala, de hacha, de
azada u hoja de espada).

Es la **única** forma de conseguir netherita: las plantillas de mejora ya no salen en ningún botín (un
modificador de botín las quita de todo, bastiones incluidos), su receta de duplicado está anulada, y
también todas las recetas de mesa de herrería que mejoraban algo a netherita, de Minecraft y de los mods
del pack. Qué pieza se convierte en cuál lo apunta `tools/desactivar_recetas.py` al anular esas recetas
(`data/forja/forja_refuerzos/`), incluidas las que salen de una etiqueta, como la armadura de mago de
netherita de Iron's Spells. Si una pieza no está en la tabla, se prueba cambiando `diamond` por
`netherite` en su nombre, y ahí solo vale el equipo, para que un bloque de diamante no se convierta en
uno de netherita.

Las armas de vanilla no se tocan. Las de Epic Knights de otros metales (cobre, estaño, plata, bronce,
acero) tampoco: conservan su receta de mesa.

## El yunque

Ocho acciones, cada una mueve la barra de trabajo:

| Acción | Δ | Acción | Δ |
|---|---|---|---|
| Golpe ligero | −3 | Punzar | +2 |
| Golpe medio | −6 | Doblar | +7 |
| Golpe fuerte | −9 | Recalcar | +13 |
| Estirar | −15 | Encoger | +16 |

La barra va de 0 a 149. Cada cabeza pide un **objetivo** —sacado de la semilla del mundo y del arma,
entre 40 y 113, como en TFC— y hasta **tres reglas** de orden según su forma (hoja de cuchillo, de
espada, de mandoble, cabeza de maza, de martillo, de hacha o de jabalina, copiadas de las piezas de
TFC).

## Calidades

A mano se mide por eficiencia: golpes dados entre golpes mínimos para llegar al objetivo cumpliendo
las reglas.

| Calidad | Cómo sale | Daño |
|---|---|---|
| Muy mala | a mano, 10 veces los golpes mínimos o más | ×0.75 |
| Mala | a mano, entre 5 y 10 | ×0.8 |
| Común | a mano, entre 2 y 5 | ×1 |
| Buena | a mano, entre 1.5 y 2 | ×1.1 |
| Excepcional | a mano, menos de 1.5 (el techo humano) | ×1.15 |
| Obra maestra | **solo Create** | ×1.25 |

Los bonos son pequeños a propósito: el daño se suma después a los encantamientos y a los árboles de
warMod. La velocidad de minado sigue la misma escala. El desgaste también: en las buenas cada punto
puede ahorrarse (hasta un 25 %), en las malas puede contar doble (hasta un 25 %).

## Create: la línea automática

El yunque es de herrero; esto es de fábrica. Todo se monta con máquinas de Create y no hace falta que
Create esté instalado para que el mod funcione: sus recetas llevan la condición de que lo esté.

1. **Escoria de netherita**: triturar arena de almas la suelta muy de vez en cuando (0,2 %); lo que sale
   casi siempre es polvo de piedra luminosa (40 %) y cuarzo (25 %). Es la única vía automática a la
   netherita del pack, así que marca también el ritmo al que se pueden reforzar las piezas de diamante en
   el yunque.
2. **Brasa de forja**: un ensamblaje secuencial. La harina de ceniza (piedra del Nether triturada) da
   cuatro vueltas por un surtidor de lava, un deployer de cuarzo y una prensa mecánica; al salir, acierta
   el 77 % de las veces y el resto se queda en chatarra. Es la pieza difícil de la línea, y a propósito no
   sale de ninguna granja de mobs: hay que montar la fábrica.
3. **Aceite de forja**: mezclar agua, una brasa y una escoria, con un quemador a tope
   (*superheated*, el del pastel de blaze).
4. **Plano de forja**: papel + una cabeza forjada **a mano**, que se devuelve. El plano dice *qué* cabeza
   se hace, no lo buena que sale: es la plantilla de esta línea. Para automatizar algo hay que haberlo
   hecho uno mismo antes.
5. **Prensado**: en una basin, el plano y el lingote (doble en las armas grandes) bajo una prensa
   mecánica, con fuego debajo. Sale la cabeza y **el plano vuelve**, así que la línea se puede cerrar en
   bucle con embudos.
6. **Reforjado a netherita**: esa misma prensa, con el quemador al máximo, convierte una pieza y un
   lingote de netherita en la pieza de netherita. Entra **tal y como esté** —forjada, encantada, gastada—
   y sale conservándolo todo: encantamientos, desgaste, nombre y su calidad.

   Reforjar no es fabricar, así que la calidad no se tira y se vuelve a sortear: **se mantiene**. El
   aceite de forja le sube **un escalón**, y a una obra maestra ya no le sube nada.

   Eso obliga a mirar lo que entra, y cuando Create avisa de lo que sale ya se lo ha llevado del
   inventario; por eso se apunta antes (`BasinInputs`) y se usa después.

   Entran también las tres piezas de netherita de Create (mochila y buzo), que sin las plantillas se
   habían quedado sin forma de hacerse.

**La calidad sale del fuego que tenga la basin debajo**:

| Quemador | Calidad |
|---|---|
| Flojeando | Común |
| Normal | Buena |
| Con pastel de blaze | Excepcional |
| **Con aceite de forja encima del pastel** | **Obra maestra** |

El aceite no es un combustible más: no alarga lo que arde, sino que aviva el quemador por encima de lo
que Create sabe hacer, durante cinco minutos. Solo prende si el quemador ya está al máximo. Create solo
tiene tres combustibles, así que ese escalón de más lo guarda este mod pegado a la entidad del quemador,
sin tocar la suya: si se quita el mod, el quemador sigue siendo un quemador normal.

Un quemador aceitado **arde en negro mientras el aceite esté haciendo algo**: hace falta que siga al
máximo, porque el aceite aviva un fuego, no lo enciende. Un pastel de blaze dura 3200 ticks y el aceite
6000, así que el fuego se apaga antes; en cuanto eso pasa el negro se va, aunque al aceite le quede
cuerda. Si se le echa otro pastel dentro de esa ventana, el aceite vuelve a valer. Create lo dibuja de
dos maneras según el motor que tenga puesto —con Flywheel o a la antigua— y se tiñe en las dos. Como el
aceite vive en un dato que no viaja solo, se le manda al cliente aparte: al aceitar, y al entregarle a
alguien un trozo de mundo con quemadores aceitados dentro. Si Create cambiara por dentro, el mod avisa
una vez y deja de pintar; el aceite seguiría dando obra maestra igual.

## Joyería

El sistema es una sola cuenta: **efecto = base de la gema × (metal + calidad de forja)**. El metal dice
cuánto rinde, la gema dice qué hace, y la forja se **suma** al metal —no multiplica—, así que va de 0,25
(cobre mal forjado) a 1,75 (netherita obra maestra).

La escalera de metal es la misma que la de las armas, para que en el servidor solo haya una: cobre y
latón 0,50 · hierro y bronce 0,75 · oro 1,00 · **lingote de diamante 1,25** · netherita 1,50. El lingote
de diamante no existía como material de joyería; se registra desde aquí.

Cada pieza tiene una banda —que manda el metal y no da nada— y uno o más engarces. **Cada engarce lleva
escrito qué activa**: la estadística de su gema, o su habilidad con una recarga. Por eso un anillo de
perdición y uno con gema superior se distinguen sin que ninguno multiplique más que el otro: uno dispara
cada 8 segundos y el otro cada 20.

El techo está cerrado por construcción: **las estadísticas salen de tres sitios como mucho** —anillo,
anillo y colgante, una por pieza—, así que son `3 × base × 1,75` y no hay un cuarto sitio donde meter
otra.

Todo esto lo reescribe `tools/joyeria.py`, que le aplana al mod sus tres capas de multiplicadores
—material, patrón y bono— y deja sus datos solo con la identidad. El escalado lo hace este mod, que es el
único que sabe con qué calidad se forjó la joya.

## Joyería: forjarla

Las joyas se hacen en el yunque y solo ahí: no hay mesa de joyería. El patrón se aprende con su item, como
siempre, y **cuál se hace se elige en el yunque**, en la misma lista de planes que las cabezas de arma.

Las gemas entran **de una en una**, y cada una es un forjado suyo con su propio calentón:

1. Lingote al rojo en el hueco principal, gema en el segundo. Sale un plan por cada patrón que el jugador se
   sepa que admita ese metal y esa gema, así que el mismo rubí en el mismo lingote de oro puede ser un anillo
   de engarce o un amuleto sencillo.
2. Al terminar queda un **aro de joya** con esa piedra puesta y la calidad de ese forjado anotada. Si al
   patrón le faltan engarces, vuelve a la fragua y se repite con la siguiente gema.
3. Con el último engarce, el aro se convierte en la joya de verdad de Iron's Jewelry —su patrón, su material
   en cada parte— y su calidad es la **media** de todas las de sus gemas.

La primera gema lleva las tres reglas de una pieza entera, porque con ella se le da forma al aro o a la
cadena; las siguientes llevan dos, que es abrir el engarce y remacharlo. Así un amuleto de tres piedras es un
trabajo y dos remates, no tres trabajos. Y el objetivo de la barra cambia en cada engarce, para que las tres
piedras de una misma pieza no se forjen tres veces igual.

Un engarce estropeado **baja la pieza pero no la arruina**: la media tira hacia el medio. Y como a martillo
no sale obra maestra —`byRatio` nunca la devuelve—, tampoco puede salirlo la media: **la joyería de obra
maestra es de la línea de Create y del botín de una raid, no de artesanía**. Eso no hace falta programarlo,
ya cae solo.

El escalado va por dos sitios, que son los dos embudos del mod donde se tiene delante la joya concreta y se
le puede leer la calidad: `CurioBaseItem.getAttributeModifiers` para las estadísticas y
`Utils.getEquippedBonuses` para las habilidades. En los dos se multiplica **la calidad del bono**, que es el
número por el que el mod escala todo lo que hace. Las recargas llevan su `scalar` a cero, así que una joya
mejor **pega más fuerte pero no dispara más a menudo**: la cadencia la decide el patrón y solo el patrón.

Los números que escribe el mod en su propio tooltip son sus bases, sin escalar —él no sabe que la forja
multiplica después—, así que la forja le añade debajo una línea con la calidad y el factor. Preferible a
reescribirle el tooltip entero, que es su formato.

**La mesa de joyería y el aldeano joyero se van.** La mesa se queda sin receta y además no abre: una mesa
puede seguir en un mundo viejo o ponerla alguien en creativo, y abriéndola daría joyas sin forjar, o sea sin
calidad. Al aldeano se le quita el sitio de trabajo de `acquirable_job_site` —con `remove`, para no llevarse
por delante los oficios de otros mods—, y sin bloque de trabajo no hay joyero.

Y el libro se reescribe: sus textos decían que la calidad la pone el material y que los patrones se compran
al joyero, y ninguna de las dos cosas es verdad ya. Se pisan **solo las claves que cambian**, para que su
inglés siga siendo el suyo cuando lo corrijan.

## Estado

**Hecho (fase 1)**: fragua con tres niveles de calor; yunque con soldadura, cabezas y refuerzo de
netherita; pantalla y pantalla de planes de TFC; 26 cabezas (20 de Epic Knights y 6 de Epic Fight)
teñidas por metal; lingote de diamante y lingotes dobles; montaje en mesa; seis calidades con sus
efectos; 100 recetas de mesa de Epic Knights y Epic Fight anuladas por `tools/desactivar_recetas.py`.

**Comprobado sin cliente**: compila, 18 pruebas en verde, y el servidor arranca con Epic Knights y Epic
Fight sin errores y con 95 + 5 recetas menos que sin las anulaciones.

**Recetas de supervivencia**: martillo (5 lingotes de hierro y 2 palos, en forma de martillo), fragua
(alto horno rodeado de 8 ladrillos) y yunque de forja (yunque + bloque de hierro). Los dos bloques
sueltan lo que son al romperlos con pico. Comprobado que ninguna choca con otra receta del pack.

**Hecho (joyería)**: los datos de Iron's Jewelry reescritos como datapack con las bases calibradas contra
los jefes del pack, el aro de joya, los planes de engarce en el yunque con una gema por forjado, la media de
calidades, los dos mixins que escalan estadísticas y habilidades, la mesa y el joyero retirados, y el libro
reescrito. 39 pruebas en verde.

**Hecho (fase 2)**: la línea de Create entera —triturado, brasa de ensamblaje secuencial, aceite, plano y
prensado en basin con la calidad según el fuego—, el blaze negro del quemador aceitado, y un mundo de
pruebas plano en `run-client/saves/`.

**Comprobado jugándolo**: triturar arena de almas suelta escoria de netherita y cuarzo; plano + lingote
en la basin dan la cabeza con su metal y su calidad, devolviendo el plano; y la bomba lleva lava de la
balsa al surtidor. De ahí salió un fallo que ninguna prueba cogía: el nivel del quemador se leía en una
propiedad `heat_level` que Create llama `blaze`, así que todo salía común y el aceite no prendía nunca.

**Se ve**: los planos llevan dibujada a tinta la cabeza que describen, sacada del arma instalada como
las propias cabezas; el quemador aceitado cambia de modelo a un **blaze negro** con su textura propia,
generada oscureciendo la de Create, no un tinte por encima; y JEI enseña la pestaña del yunque —cabezas,
soldadura y refuerzos—, las cabezas de los tres metales, y explicaciones colgadas de la netherita, la
fragua, el yunque, el aceite, la brasa y el plano.

**Compilar contra Create y JEI**: para el modelo del blaze negro y la pestaña de JEI hace falta tener sus
tipos delante. Los jars están en `libs/` y son solo de compilación: no van dentro del jar y el mod arranca
sin ellos. Ver `libs/README.md`.

**Animaciones**: cuatro escenas de ponder —la fragua, su chimenea, de qué depende la calidad y el aceite
de forja—, más la del yunque. Los escenarios los fabrica `tools/ponder_escenarios.py` y los textos los
saca al archivo de idioma `tools/ponder_textos.py` leyendo el propio código, para no tenerlos en dos
sitios.

**Refuerzos**: la tabla se generó contra el pack de verdad (163 mods): 53 piezas, incluidas las tres de
Create que se habían quedado sin forma de fabricarse. De paso se arregló la herramienta, que solo miraba
las recetas de la raíz de cada mod y se saltaba las que están en subcarpetas.

**Joyería en el juego (2026-09-27)**: los patrones de serie (`unlockedByDefault`, que el mod da por
verdadero si no viene) no están en su lista de aprendidos, así que el yunque no ofrecía el anillo de
engarce a nadie; ahora cuenta los de serie y los aprendidos, y `joyeria.py` copia ese campo para que los
de mazmorra no salgan sabidos. Con algo en el hueco de arriba solo salen los planes que usan las dos cosas
(las cabezas piden el de arriba vacío). El aro a medias se dibuja con el renderizador de Iron's —su metal y
sus gemas— y la lista de planes y el botón enseñan la joya que va a salir. Nombres de joyas, gemas y partes
en español.

**Falta**: probar en el juego la mezcladora (el aceite) y el ensamblaje secuencial, y la fase 1 entera
—chimenea, soldadura, el minijuego y el refuerzo en el yunque—; llevarlo al pack; decidir la licencia de
las texturas antes de publicar; y repasar el balance (lingote de diamante, cargas de la fragua, el 0,2 % de
la escoria, los 5 minutos del aceite y si el reforjado debe admitir toda la escalera de calidades).
