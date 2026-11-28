#!/usr/bin/env python3
"""Saca los textos de las animaciones de ponder al archivo de idioma.

Ponder no enseña el texto que lleva escrito el código: lo usa de reserva y busca una clave generada en el
archivo de idioma. Si la clave no está, sale la clave en pantalla. Para no tener el mismo texto escrito en
dos sitios, aquí se lee el código de las escenas y se generan las claves solas.

    python3 tools/ponder_textos.py
"""
import json
import re
from collections import OrderedDict
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ESCENAS = RAIZ / "src/main/java/com/forja/compat/ponder"
IDIOMAS = RAIZ / "src/main/resources/assets/forja/lang"
MOD = "forja"

# El español vive en el código de las escenas; el inglés, aquí.
INGLES = {
    "Poner el metal al rojo": "Bringing metal to a glow",
    "La fragua es donde el lingote se pone al rojo antes de llevarlo al yunque":
        "The hearth is where the ingot is brought to a glow before it goes to the anvil",
    "Fría no sirve de nada: necesita lava justo debajo, siempre":
        "Cold it does nothing: it needs lava right underneath, always",
    "Échale el lingote y espera: saldrá al rojo, y así aguanta unos cuantos martillazos":
        "Drop the ingot in and wait: it comes out glowing, and that lasts a few hammer blows",
    "Con la lava sola llega para el hierro y el oro. Para el diamante y la netherita hace falta chimenea":
        "Lava alone covers iron and gold. Diamond and netherite need a chimney",
    "La chimenea de la fragua": "The hearth's chimney",
    "Encima de la fragua se levanta una columna hueca de ladrillos":
        "Above the hearth you raise a hollow column of bricks",
    "En la fila de la fragua van a los lados y detrás. El frente se deja libre, que es por donde se usa":
        "On the hearth's own row they go at the sides and behind. The front stays open: that is where you use it",
    "A tres filas de alto, contando la de la fragua, ya pone el diamante al rojo":
        "Three rows tall, counting the hearth's own, already brings diamond to a glow",
    "A seis, lo máximo: es lo único que pone al rojo la netherita para reforjar":
        "Six is the most, and the only thing that brings netherite to a glow for reforging",
    "Más alta no calienta más. Y el hueco del medio tiene que quedar vacío":
        "Taller heats no more. And the middle must stay hollow",
    "El aceite de forja": "Forge oil",
    "Una basin con la prensa encima hace las cabezas, y el fuego de abajo decide su calidad":
        "A basin with a press above makes the heads, and the fire below decides their quality",
    "Con un pastel de blaze, el quemador llega a su tope y salen excepcionales":
        "With a blaze cake the burner reaches its top and they come out exceptional",
    "El aceite de forja no es combustible: se le echa a un quemador que ya esté a tope y lo lleva un escalón más allá":
        "Forge oil is not fuel: you give it to a burner already at its top and it takes it one step beyond",
    "Se nota porque el blaze arde negro. Mientras dure, lo que salga de la basin es obra maestra":
        "You can tell because the blaze burns black. While it lasts, whatever the basin makes is a masterwork",
    "Dura cinco minutos, más que el pastel. Si el pastel se apaga antes, el negro se va: dale otro y vuelve":
        "It lasts five minutes, longer than the cake. If the cake dies first the black goes: give it another and it returns",
    "De qué depende la calidad": "What the quality depends on",
    "Un lingote y su plano, prensados en la basin, dan la cabeza de un arma":
        "An ingot and its plan, pressed in the basin, make a weapon head",
    "Que salga buena o mala no depende de la suerte: lo decide el fuego que tenga debajo":
        "Whether it comes out good or bad is not luck: the fire underneath decides it",
    "Con el quemador flojeando, la cabeza sale común":
        "With the burner dying down, the head comes out common",
    "Con el quemador a fuego normal, buena": "With the burner at normal heat, good",
    "Con un pastel de blaze, excepcional: es el techo de lo que puede hacer un herrero":
        "With a blaze cake, exceptional: the ceiling of what a smith can do",
    "Todavía hay un escalón por encima, el de obra maestra, y lo da el aceite de forja":
        "There is still one step above, the masterwork, and forge oil is what gives it",
    "Forjar un arma": "Forging a weapon",
    "Las armas no se hacen en la mesa: su cabeza se forja aquí, a martillazos":
        "Weapons are not made at the table: their head is forged here, with the hammer",
    "Primero el lingote pasa por la fragua, que lo pone al rojo. Frío, el yunque no lo admite":
        "First the ingot goes through the hearth, which brings it to a glow. Cold, the anvil will not take it",
    "Al rojo y en el yunque, se elige qué arma se quiere y se empieza a golpear":
        "Glowing and on the anvil, you pick which weapon you want and start hammering",
    "Cada golpe mueve la aguja. Hay que dejarla justo en la marca, y cumplir las reglas de los últimos golpes":
        "Each blow moves the pointer. Leave it right on the mark, and satisfy the rules for the last blows",
    "Cuantos menos golpes de más des, mejor sale: de muy mala a excepcional según lo limpio que forjes":
        "The fewer wasted blows, the better it turns out: from awful to exceptional depending on how cleanly you forge",
    "La cabeza sola no es un arma: con un asta en la mesa se monta, y ahí ya sale el arma entera":
        "A head alone is not a weapon: with a hilt at the table it is assembled, and out comes the whole weapon",
}

TITULO = re.compile(r'scene\.title\("([^"]+)",\s*"([^"]+)"\)')
TEXTO = re.compile(r'\.text\("([^"]+)"\)')


def main():
    es, en = OrderedDict(), OrderedDict()
    for archivo in sorted(ESCENAS.glob("*Scenes.java")):
        fuente = archivo.read_text()
        # Cada escena empieza en su title() y llega hasta el siguiente.
        cortes = [m.start() for m in TITULO.finditer(fuente)] + [len(fuente)]
        for i, m in enumerate(TITULO.finditer(fuente)):
            escena, titulo = m.group(1), m.group(2)
            cuerpo = fuente[m.end():cortes[i + 1]]
            es[f"{MOD}.ponder.{escena}.header"] = titulo
            en[f"{MOD}.ponder.{escena}.header"] = INGLES.get(titulo, titulo)
            for n, texto in enumerate(TEXTO.findall(cuerpo), start=1):
                es[f"{MOD}.ponder.{escena}.text_{n}"] = texto
                en[f"{MOD}.ponder.{escena}.text_{n}"] = INGLES.get(texto, texto)

    faltan = [t for t in es.values() if t not in INGLES]
    for idioma, textos in (("es_es", es), ("en_us", en)):
        p = IDIOMAS / f"{idioma}.json"
        datos = json.loads(p.read_text(), object_pairs_hook=OrderedDict)
        datos = OrderedDict((k, v) for k, v in datos.items() if not k.startswith(f"{MOD}.ponder."))
        datos.update(textos)
        p.write_text(json.dumps(datos, indent=2, ensure_ascii=False) + "\n")

    print(f"{len(es)} claves de ponder")
    for t in faltan:
        print(f"  sin traducir al inglés: {t}")


if __name__ == "__main__":
    main()
