# Texturas y sonidos de terceros

Las texturas de este mod salen, **provisionalmente**, de TerraFirmaCraft (rama `1.21.x` de
https://github.com/TerraFirmaCraft/TerraFirmaCraft), que se publica bajo la **EUPL-1.2** — su README
lo aplica a todo el proyecto salvo lo que se indica aparte, y las texturas no se indican aparte.

| Aquí | Original en TFC | Cambios |
|---|---|---|
| `textures/gui/anvil.png`, `gui/anvil_plan.png` | `textures/gui/anvil.png`, `gui/anvil_plan.png` | ninguno |
| `textures/item/hammer.png` | `item/metal/hammer/wrought_iron.png` | ninguno |
| `textures/item/double_iron_ingot.png` | `item/metal/double_ingot/wrought_iron.png` | ninguno |
| `textures/item/double_gold_ingot.png` | `item/metal/double_ingot/gold.png` | ninguno |
| `textures/item/diamond_ingot.png` | `item/metal/ingot/silver.png` | teñida de diamante |
| `textures/item/double_diamond_ingot.png` | `item/metal/double_ingot/silver.png` | teñida de diamante |
| `textures/item/head_<forma>.png` | `item/metal/<pieza>/wrought_iron.png` (knife_blade, sword_blade, mace_head, hammer_head, axe_head, javelin_head) | pasadas a gris claro para teñirlas en el juego |
| `textures/block/hearth_side.png` (+ `.mcmeta`), `hearth_top.png` | `block/devices/blast_furnace/side_lit.png`, `top_lit.png` | ninguno |
| `textures/block/hearth_side_off.png`, `hearth_top_off.png` (fragua apagada) | `block/devices/blast_furnace/side.png`, `top.png` | ninguno |
| `textures/block/anvil_body.png`, `anvil_top.png` | `block/metal/block/wrought_iron.png`, `block/metal/smooth/wrought_iron.png` | ninguno |

Las que llevan cambios se regeneran con `tools/texturas_tfc.py`.

Están para **probar**. El código del mod es MIT; estas imágenes no. Antes de publicarlo hay dos caminos:

1. **Sustituirlas** por texturas propias, y el mod queda MIT entero.
2. **Publicar con ellas**, citando a TerraFirmaCraft y distribuyendo estas imágenes bajo EUPL-1.2 con
   su texto de licencia al lado. El código puede seguir siendo MIT, pero hay que dejarlo dicho en la
   página y en el jar.

La pantalla del yunque usa la maquetación de la de TFC porque usa su textura: si se cambia por una
propia, hay que mantener las mismas coordenadas o tocar `client/AnvilScreen`.

## GregTech

`textures/item/hot_overlay.png` es `textures/item/material_sets/metallic/ingot_hot_overlay.png` de
GregTech CEu Modern (https://github.com/GregTechCEu/GregTech-Modern), bajo **LGPL-3.0**: el brillo del
lingote caliente de TerraFirmaGreg. En el juego se estira sobre la silueta de cada lingote
(`client/HotSprites`). Se puede publicar citando a GregTech y con la licencia LGPL-3.0 al lado.

## Epic Knights y Epic Fight

Las cabezas de arma **no llevan ninguna textura suya dentro del jar**: se generan en cada cliente, al
cargar el atlas, a partir de las que el jugador tiene instaladas (`client/HeadSprites`). Epic Knights es
All Rights Reserved y Epic Fight GPL-3.0; así no se redistribuye nada de ninguno.

## Sonidos

`sounds/anvil/hit1-4.ogg` (el martillazo) y `sounds/hearth/blow1.ogg` (el fuelle) salen de
`sounds/block/anvil/` y `sounds/block/bellows/` de TerraFirmaCraft. Su README los publica como **CC0**
salvo que se diga otra cosa, y de estos no se dice: se pueden usar y publicar sin condiciones.
