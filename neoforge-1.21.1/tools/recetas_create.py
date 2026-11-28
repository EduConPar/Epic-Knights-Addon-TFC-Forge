#!/usr/bin/env python3
"""Genera las recetas de Create de la línea automática.

- Triturar arena de almas da polvo de piedra luminosa, cuarzo y, muy de vez en cuando, escoria de netherita.
- La brasa de forja se monta en una cinta en bucle: surtidor de lava, deployer de cuarzo y prensa.
- Mezclar agua, esa brasa y esa escoria, con calor, da el aceite de forja.
- La misma prensa reforja a netherita una pieza de diamante sin estrenar, con un lingote de netherita.
- Prensar en una basin un lingote junto al plano de una cabeza da esa cabeza; el plano se devuelve, así
  que la línea puede funcionar sola con el plano dando vueltas en un bucle de embudos.

Todas llevan la condición de que Create esté instalado: sin él, su tipo de receta no existe y el
servidor se quejaría al leerlas.

    python3 tools/recetas_create.py
"""
import json
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
OUT = RAIZ / "src/main/resources/data/forja/recipe/create"

HEADS = ["stylet", "shortsword", "katzbalger", "estoc", "bastardsword", "flamebladedsword", "claymore",
         "zweihander", "heavymace", "morgenstern", "chainmorgenstern", "heavywarhammer", "lucernhammer",
         "lochaberaxe", "concavehalberd", "pike", "ahlspiess", "ranseur", "guisarme", "chivalrylance",
         "dagger", "longsword", "tachi", "greatsword", "spear", "uchigatana"]
# Los que piden lingote doble en el yunque lo piden también aquí.
DOBLES = {"claymore", "zweihander", "heavymace", "heavywarhammer", "lochaberaxe", "concavehalberd", "greatsword"}
METALES = {"iron": "#c:ingots/iron", "gold": "#c:ingots/gold", "diamond": "#forja:ingots/diamond"}
DOBLE = {"iron": "forja:double_iron_ingot", "gold": "forja:double_gold_ingot", "diamond": "forja:double_diamond_ingot"}

CREATE = {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "create"}]}


def ingrediente(id):
    return {"tag": id[1:]} if id.startswith("#") else {"item": id}


def plano(head):
    return {"type": "neoforge:components", "items": "forja:plan", "components": {"forja:plano": head}, "strict": False}


def paso(tipo, extras):
    """Un paso del ensamblaje: entra la brasa a medias, sale la brasa a medias."""
    return {"type": tipo, "ingredients": [{"item": "forja:incomplete_ember"}] + extras,
            "results": [{"id": "forja:incomplete_ember"}]}


def condicion(*espacios):
    """Que estén los mods de los que salen las dos piezas; si no, la receta ni se lee."""
    faltan = [{"type": "neoforge:mod_loaded", "modid": e} for e in sorted(set(espacios)) if e != "minecraft"]
    if not faltan:
        return {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "create"}]}

    return {"neoforge:conditions": [{"type": "neoforge:and", "values": [
        {"type": "neoforge:mod_loaded", "modid": "create"}, *faltan]}]}


def refuerzos():
    """Reforjar a netherita en la basin, la misma prensa que hace las cabezas.

    Entra la pieza tal y como esté —forjada, encantada, gastada— y sale de netherita conservándolo todo.
    Con el fuego al máximo mantiene su calidad; con aceite de forja sube un escalón, y a una obra maestra
    ya no le sube nada.
    """
    tabla = json.loads((RAIZ / "src/main/resources/data/forja/forja_refuerzos/generados.json").read_text())
    hechas = 0
    for entrada, salida in sorted(tabla["refuerzos"].items()):
        espacios = [entrada.lstrip("#").split(":")[0], salida.split(":")[0]]
        # Ingrediente normal: entra la pieza tal cual esté, forjada, encantada o gastada. Lo que traiga
        # se lo queda la pieza de netherita (ver CreateQuality), así que no hay nada que filtrar.
        if entrada.startswith("#"):
            pieza = {"tag": entrada[1:]}
            nombre = entrada[1:].replace(":", "_").replace("/", "_")
        else:
            pieza = {"item": entrada}
            nombre = entrada.replace(":", "_")

        (OUT / f"netherita_{nombre}.json").write_text(json.dumps({
            **condicion(*espacios), "type": "create:compacting", "heat_requirement": "superheated",
            "ingredients": [pieza, {"tag": "c:ingots/netherite"}],
            "results": [{"id": salida}],
        }, indent=2) + "\n")
        hechas += 1

    return hechas


def main():
    if OUT.exists():
        for viejo in OUT.glob("*.json"):
            viejo.unlink()
    OUT.mkdir(parents=True, exist_ok=True)

    (OUT / "escoria_de_netherita.json").write_text(json.dumps({
        **CREATE, "type": "create:crushing", "processing_time": 400,
        "ingredients": [{"item": "minecraft:soul_sand"}],
        "results": [{"id": "minecraft:glowstone_dust", "chance": 0.4}, {"id": "minecraft:quartz", "chance": 0.25},
                    {"id": "minecraft:netherite_scrap", "chance": 0.002}],
    }, indent=2) + "\n")

    # La brasa: harina de ceniza dando cuatro vueltas por un surtidor de lava, un deployer de cuarzo
    # y una prensa. Es lo difícil de la línea, y lo único que no puede salir de una granja de mobs.
    (OUT / "brasa_de_forja.json").write_text(json.dumps({
        **CREATE, "type": "create:sequenced_assembly",
        "ingredient": {"item": "create:cinder_flour"},
        "transitional_item": {"id": "forja:incomplete_ember"},
        "loops": 4,
        "results": [
            {"id": "forja:forge_ember", "chance": 100.0},
            {"id": "create:cinder_flour", "chance": 15.0},
            {"id": "minecraft:quartz", "chance": 10.0},
            {"id": "minecraft:netherrack", "chance": 5.0},
        ],
        "sequence": [
            paso("create:filling", [{"type": "neoforge:single", "amount": 250, "fluid": "minecraft:lava"}]),
            paso("create:deploying", [{"item": "minecraft:quartz"}]),
            paso("create:pressing", []),
        ],
    }, indent=2) + "\n")

    (OUT / "aceite_de_forja.json").write_text(json.dumps({
        **CREATE, "type": "create:mixing", "heat_requirement": "superheated",
        "ingredients": [
            {"item": "forja:forge_ember"},
            {"item": "minecraft:netherite_scrap"},
            {"type": "neoforge:single", "amount": 250, "fluid": "minecraft:water"},
        ],
        "results": [{"id": "forja:forge_oil"}],
    }, indent=2) + "\n")

    reforjados = refuerzos()
    print(f"{reforjados} recetas de reforjado a netherita")

    for head in HEADS:
        for metal, tag in METALES.items():
            entrada = ingrediente(DOBLE[metal] if head in DOBLES else tag)
            (OUT / f"{head}_{metal}.json").write_text(json.dumps({
                **CREATE, "type": "create:compacting", "heat_requirement": "heated",
                "ingredients": [plano(head), entrada],
                "results": [
                    {"id": f"forja:{head}_head", "components": {"forja:metal": metal}},
                    {"id": "forja:plan", "components": {"forja:plano": head}},
                ],
            }, indent=2) + "\n")

    print(f"{len(list(OUT.glob('*.json')))} recetas de Create en {OUT.relative_to(RAIZ)}")


if __name__ == "__main__":
    main()
