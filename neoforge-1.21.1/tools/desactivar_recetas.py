#!/usr/bin/env python3
"""Anula las recetas de mesa de las armas que ahora salen del yunque, y las de netherita.

Busca dentro de los jars de Epic Knights y de Epic Fight todas las recetas cuyo resultado sea un arma
de hierro, oro, diamante o netherita de las que forja este mod, y escribe en
src/main/resources/data/<mod>/recipe/ un fichero con el mismo nombre y la condición
`neoforge:false`. Como forja carga después de esos mods, su versión pisa la original y la receta
desaparece.

Además anula, en todos los mods del pack y en Minecraft, las recetas de mesa de herrería que mejoran
algo a netherita: ahora eso se hace reforzando la pieza en el yunque.

Las armas de otros metales (cobre, estaño, plata, bronce, acero) no se tocan.

    python3 tools/desactivar_recetas.py [carpeta_de_mods]
"""
import json
import sys
import zipfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
MODS = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ.parent / "mazmorras/run-mods/mods"

EK = ["stylet", "shortsword", "katzbalger", "estoc", "bastardsword", "flamebladedsword", "claymore", "zweihander",
      "heavymace", "morgenstern", "chainmorgenstern", "heavywarhammer", "lucernhammer", "lochaberaxe",
      "concavehalberd", "pike", "ahlspiess", "ranseur", "guisarme", "chivalrylance"]
EF = ["dagger", "longsword", "tachi", "greatsword", "spear"]

ARMAS = set()
for tipo in EK:
    for metal in ["iron", "gold", "diamond", "netherite"]:
        ARMAS.add(f"magistuarmory:{metal}_{tipo}")
for tipo in EF:
    for metal in ["iron", "golden", "diamond", "netherite"]:
        ARMAS.add(f"epicfight:{metal}_{tipo}")
ARMAS.add("epicfight:uchigatana")

# La marca distingue las anulaciones que genera esta herramienta de las que se escriben a mano (como la
# de la plantilla de netherita): al regenerar solo se borran las suyas.
ANULADA = {"neoforge:conditions": [{"type": "neoforge:false"}], "forja:generada_por": "tools/desactivar_recetas.py"}


def es_mejora_de_netherita(receta):
    """Una receta de mesa de herrería cuyo añadido es un lingote de netherita."""
    if receta.get("type") != "minecraft:smithing_transform":
        return False
    extra = receta.get("addition") or {}
    extra = extra[0] if isinstance(extra, list) and extra else extra
    return isinstance(extra, dict) and (extra.get("item") == "minecraft:netherite_ingot"
                                        or extra.get("tag") in ("c:ingots/netherite", "forge:ingots/netherite"))


def resultado(receta):
    r = receta.get("result")
    if isinstance(r, dict):
        return r.get("id") or r.get("item")
    return r if isinstance(r, str) else None


def main():
    armas = [j for j in MODS.glob("*.jar") if j.name.startswith(("epic-knights", "epic-fight"))]
    if not armas:
        sys.exit(f"No encuentro Epic Knights ni Epic Fight en {MODS}")
    # Minecraft también. En el entorno, sus datos están en el jar de recursos de Minecraft, y lo que
    # NeoForge cambia de ellos (como la receta de duplicar la plantilla), en su jar «merged».
    artefactos = RAIZ / "build/moddev/artifacts"
    vanilla = sorted(artefactos.glob("neoforge-*-client-extra-aka-minecraft-resources.jar")) + sorted(artefactos.glob("neoforge-*-merged.jar"))
    jars = sorted(MODS.glob("*.jar")) + vanilla

    # Se limpia lo generado antes, para que un arma que se deje de forjar recupere su receta. Solo lo que
    # lleva la marca: Epic Fight guarda sus recetas de netherita bajo «minecraft», y ahí hay anulaciones
    # escritas a mano que no son de esta herramienta.
    for viejo in (RAIZ / "src/main/resources/data").glob("*/recipe/*.json"):
        try:
            if json.loads(viejo.read_text()) == ANULADA:
                viejo.unlink()
        except ValueError:
            pass

    anuladas = []
    mejoras = []
    refuerzos = {}
    for jar in jars:
        try:
            z = zipfile.ZipFile(jar)
        except zipfile.BadZipFile:
            continue
        with z:
            for nombre in z.namelist():
                partes = nombre.split("/")
                # data/<mod>/recipe/<lo que sea>.json. Ojo con el «lo que sea»: hay mods que las guardan
                # en subcarpetas —Create, sin ir más lejos— y mirando solo la raíz se quedaban fuera.
                if len(partes) < 4 or partes[0] != "data" or partes[2] != "recipe" or not nombre.endswith(".json"):
                    continue
                try:
                    receta = json.loads(z.read(nombre))
                except (ValueError, UnicodeDecodeError):
                    continue
                es_arma = jar in armas and resultado(receta) in ARMAS
                es_mejora = es_mejora_de_netherita(receta)
                if es_mejora:
                    base = receta.get("base") or {}
                    base = base[0] if isinstance(base, list) and base else base
                    # La base puede ser un objeto o una etiqueta (la armadura de mago de Iron's Spells sale
                    # de «cualquier armadura de mago»): las etiquetas se apuntan con # delante.
                    if isinstance(base, dict) and resultado(receta):
                        if base.get("item"):
                            refuerzos[base["item"]] = resultado(receta)
                        elif base.get("tag"):
                            refuerzos["#" + base["tag"]] = resultado(receta)
                if es_arma or es_mejora:
                    destino = RAIZ / "src/main/resources" / nombre
                    destino.parent.mkdir(parents=True, exist_ok=True)
                    destino.write_text(json.dumps(ANULADA, indent=2) + "\n")
                    receta_id = "/".join(partes[3:])[:-5]
                    linea = f"{partes[1]}:{receta_id} -> {resultado(receta)}"
                    (anuladas if es_arma else mejoras).append((jar.name, linea))

    print(f"{len(anuladas)} recetas de armas anuladas")
    print(f"{len(mejoras)} mejoras a netherita anuladas:")
    for jar, linea in sorted(mejoras):
        print(f"   [{jar[:34]}] {linea}")

    faltan = ARMAS - {a[1].split(" -> ")[1] for a in anuladas}
    # La tabla de refuerzos: qué pieza de diamante se convierte en cuál al reforzarla en el yunque.
    tabla = RAIZ / "src/main/resources/data/forja/forja_refuerzos/generados.json"
    tabla.parent.mkdir(parents=True, exist_ok=True)
    tabla.write_text(json.dumps({"refuerzos": dict(sorted(refuerzos.items()))}, indent=2) + "\n")
    print(f"{len(refuerzos)} refuerzos apuntados en {tabla.relative_to(RAIZ)}")

    # Para anular la receta de otro mod hay que cargar después de él: se avisa de los que no se declaran.
    toml = (RAIZ / "src/main/resources/META-INF/neoforge.mods.toml").read_text()
    espacios = {linea.split(":")[0] for _, linea in anuladas + mejoras}
    sin_orden = sorted(ns for ns in espacios if ns != "minecraft" and f'modId="{ns}"' not in toml)
    if sin_orden:
        print("OJO: declara estos mods en neoforge.mods.toml con ordering=AFTER:", ", ".join(sin_orden))

    if faltan:
        print(f"{len(faltan)} armas sin receta que anular (no la tienen, o no están en el pack):")
        for arma in sorted(faltan):
            print("  ", arma)


if __name__ == "__main__":
    main()
