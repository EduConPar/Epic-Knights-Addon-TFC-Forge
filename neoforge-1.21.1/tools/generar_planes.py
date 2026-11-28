#!/usr/bin/env python3
"""Genera los planes de forja de las armas del pack.

Un plan por arma y metal, en data/forja/forja_planes/. Las reglas van por forma de arma, no por
metal, igual que en TerraFirmaCraft: una espada se forja igual en bronce que en acero, y lo que
cambia es el objetivo, que sale de la semilla del mundo (el plan no lo fija).

Los juegos de reglas son los de TFC para la pieza equivalente: hoja de espada, de cuchillo, de
guadaña, cabeza de maza, de martillo, de hacha y de jabalina.

Si un mod no está instalado, sus planes se cargan igual pero el yunque los salta al no existir el
objeto; no hace falta generar un juego por pack.

    python3 tools/generar_planes.py
"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/data/forja/forja_planes"

R = lambda golpe, cuando: {"golpe": golpe, "cuando": cuando}

FORMAS = {
    "cuchillo": [R("draw", "third_last"), R("draw", "second_last"), R("hit_light", "last")],
    "espada":   [R("bend", "third_last"), R("bend", "second_last"), R("hit_light", "last")],
    "mandoble": [R("bend", "third_last"), R("draw", "second_last"), R("hit_light", "last")],
    "maza":     [R("shrink", "not_last"), R("bend", "not_last"), R("hit_light", "last")],
    "martillo": [R("shrink", "not_last"), R("punch", "last")],
    "hacha":    [R("upset", "third_last"), R("hit_light", "second_last"), R("punch", "last")],
    "asta":     [R("draw", "third_last"), R("hit_light", "second_last"), R("hit_light", "last")],
    "lingote":  [R("hit_light", "last")],
}

# Epic Knights: veinte armas, en cada metal que tiene tocho aquí.
EPIC_KNIGHTS = {
    "stylet": "cuchillo",
    "shortsword": "espada", "katzbalger": "espada", "estoc": "espada",
    "bastardsword": "espada", "flamebladedsword": "espada",
    "claymore": "mandoble", "zweihander": "mandoble",
    "heavymace": "maza", "morgenstern": "maza", "chainmorgenstern": "maza",
    "heavywarhammer": "martillo", "lucernhammer": "martillo",
    "lochaberaxe": "hacha", "concavehalberd": "hacha",
    "pike": "asta", "ahlspiess": "asta", "ranseur": "asta", "guisarme": "asta", "chivalrylance": "asta",
}
METALES = ["copper", "iron", "gold", "tin", "silver", "bronze", "steel"]

# Las de vanilla y las de cobre de Copper Age Backport.
SUELTAS = [
    ("iron", "minecraft:iron_sword", "espada"),
    ("iron", "minecraft:iron_axe", "hacha"),
    ("gold", "minecraft:golden_sword", "espada"),
    ("gold", "minecraft:golden_axe", "hacha"),
    ("copper", "copperagebackport:copper_sword", "espada"),
    ("copper", "copperagebackport:copper_axe", "hacha"),
]

# El tocho también se puede devolver a lingote, a martillazos. Hacen falta objetos concretos, así que
# se ponen los de todos los mods conocidos que los traen; el yunque salta los que no estén.
# (En NeoForge, Epic Knights solo registra el de acero: estaño, plata y bronce los tiene que poner
# otro mod.)
LINGOTES = {
    "iron": ["minecraft:iron_ingot"], "gold": ["minecraft:gold_ingot"], "copper": ["minecraft:copper_ingot"],
    "steel": ["magistuarmory:steel_ingot", "createbigcannons:steel_ingot"],
    "bronze": ["createbigcannons:bronze_ingot", "magistuarmory:bronze_ingot"],
    "tin": ["magistuarmory:tin_ingot"], "silver": ["magistuarmory:silver_ingot"],
}


def plan(metal, salida, forma):
    return {"entrada": f"forja:{metal}_blank", "salida": salida, "reglas": FORMAS[forma]}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.json"):
        old.unlink()

    planes = {}
    for metal in METALES:
        for arma, forma in EPIC_KNIGHTS.items():
            planes[f"{metal}_{arma}"] = plan(metal, f"magistuarmory:{metal}_{arma}", forma)
        for lingote in LINGOTES[metal]:
            planes[f"{metal}_lingote_{lingote.split(':')[0]}"] = plan(metal, lingote, "lingote")

    for metal, salida, forma in SUELTAS:
        planes[salida.replace(":", "_")] = plan(metal, salida, forma)

    for nombre, datos in planes.items():
        (OUT / f"{nombre}.json").write_text(json.dumps(datos, indent=2, ensure_ascii=False) + "\n")

    print(f"{len(planes)} planes en {OUT}")


if __name__ == "__main__":
    main()
