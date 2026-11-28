#!/usr/bin/env python3
"""Rehace la joyería de Iron's Jewelry para que encaje con la forja.

El sistema queda así: **el metal dice cuánto rinde, la gema dice qué hace, y la calidad de forja se suma
al metal**. Una sola cuenta: `efecto = base de la gema x (metal + forja)`.

Para eso hay que quitarle al mod los multiplicadores que lleva repartidos —uno por material, otro por
patrón y otro por bono, tres capas encadenadas que no hay quien siga— y dejarlos todos en 1. El escalado
lo hace el mod de la forja, que es el único que sabe con qué calidad se forjó la joya.

Lo que queda en sus datos es solo identidad: qué gema hace qué, qué engarces tiene cada pieza, qué
activa cada engarce y cada cuánto.

    python3 tools/joyeria.py [carpeta-de-mods]
"""
import json
import sys
import zipfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
MODS = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ.parent / "mazmorras/run-mods/mods"
DATOS = RAIZ / "src/main/resources/data"
MARCA = "forja:generada_por"

# --- Los metales, por escalón. Es la misma escalera que las armas. -------------------------------
ESCALONES = {
    "pobre": ["copper", "brass"],
    "comun": ["iron", "bronze"],
    "bueno": ["gold"],
    "fino": ["forja:diamond_ingot"],
    "supremo": ["netherite"],
}
# Cada tope incluye los de abajo: un anillo que admite «fino» admite también cobre.
TOPES = ["pobre", "comun", "bueno", "fino", "supremo"]

# --- Qué hace cada gema. El multiplicador ya no sale de aquí. ------------------------------------
GEMAS = ["amethyst", "lapis", "emerald", "peridot", "topaz", "diamond_gem",
         "garnet", "moonstone", "onyx", "ruby", "sapphire"]

# --- Las bases de cada estadística ----------------------------------------------------------------
# Lo que da una gema antes de multiplicar. Calibrado contra los jefes de Cataclysm, Bosses'Rise y
# Aquamirae: cada gema al máximo —tres engarces de netherita obra maestra, x5,25— vale en torno a un
# 10 % de su propio eje, que es lo que puede aportar la cuarta capa de poder de un jugador sin decidir
# la pelea. La esquiva y la velocidad van cortas a propósito porque son las que peor escalan en PvP; la
# experiencia y el minado van largas porque no tocan el combate.
BASES = {
    "ruby": 0.75,        # vida: tres al máximo son 2 corazones
    "diamond": 0.25,     # armadura: 13 % menos daño por golpe... y nada sobre armadura obra maestra
    "topaz": 1.0,        # dureza: vale un cuarto que un punto de armadura, de ahí el número
    "sapphire": 0.01,    # esquiva: 5,25 % al máximo
    "garnet": 3.0,       # daño, en centésimas: +3 % por engarce
    "netherite": 3.0,    # el mismo daño, que este material también lo da
    "amethyst": 0.4,     # perforación de armadura
    "platinum": 0.4,     # la misma perforación
    "onyx": 0.03,        # daño crítico
    "moonstone": 0.03,   # daño de flecha
    "emerald": 0.01,     # velocidad de movimiento
    "silver": 0.01,      # la misma velocidad
    "lapis": 0.05,       # experiencia
    "peridot": 0.05,     # velocidad de minado
    "gold": 0.05,        # la misma
}

# Las habilidades pegan más fuerte que las estadísticas porque llevan recarga, pero sus bases venían del
# sistema viejo. Se quedan a la mitad, y sus `scalar` a cero como todo lo demás.
ACCIONES = {
    "amethyst": 2.0,     # espinas
    "copper": 2.0,       # rayo
    "onyx": 1.5,         # curación
    "iron": 1.5,         # empujón
    "platinum": 1.5,     # el mismo
    "peridot": -1.5,     # tirón
    "topaz": -1.5,       # el mismo, hacia uno
    "diamond": 1.0,      # daño mágico
}

# --- Las piezas -----------------------------------------------------------------------------------
# engarces: (qué activa, tope de metal de ese engarce, recarga en ticks o None)
ANILLOS = {
    # Estadística: el plano sube el tope de metal, no la potencia.
    "gemset_ring":          ("bueno",   [("attribute", None)]),
    "improved_gemset_ring": ("fino",    [("attribute", None)]),
    "superior_gemset_ring": ("supremo", [("attribute", None), ("on_attack", 400)]),
    # Habilidad: la gema dice qué, el patrón dice cuándo y cada cuánto.
    "barbed_band":          ("supremo", [("on_attack", 60)]),
    "stalwart_ring":        ("fino",    [("on_shield_block", 80)]),
    "sharpshooter_loop":    ("fino",    [("on_projectile_hit", 100)]),
    "bane_ring":            ("supremo", [("on_attack", 160)]),
    # Utilidad: la gema está fijada y no escala.
    "tearstone_ring":       ("supremo", [("effect_immunity", None)]),
}
COLGANTES = {
    "simple_amulet":        ("bueno",   [("attribute", None)]),
    "rhinestone_amulet":    ("supremo", [("attribute", None), ("on_attack", 400), ("on_take_damage", 400)]),
    "amulet_of_protection": ("supremo", [("on_take_damage", 200)]),
}
# Éstos se quedan como están salvo por aplanarles el multiplicador: su gema es fija.
FIJOS = ["piglin_signet_ring", "haggler_ring"]
# Y éstos desaparecen: sin engarce no tienen nada que hacer en el sistema nuevo.
FUERA = ["simple_band", "simple_chain"]


def etiquetas_de_metal():
    """Una etiqueta de material por tope, cada una con los escalones de abajo incluidos."""
    carpeta = DATOS / "forja/tags/irons_jewelry/material"
    carpeta.mkdir(parents=True, exist_ok=True)
    acumulado = []
    for tope in TOPES:
        acumulado += [m if ":" in m else f"irons_jewelry:{m}" for m in ESCALONES[tope]]
        (carpeta / f"metal_hasta_{tope}.json").write_text(
            json.dumps({"values": list(acumulado)}, indent=2) + "\n")

    return len(TOPES)



# Qué banda o cadena usa cada pieza, y hasta qué metal admite. Cada parte lleva un tope distinto, así
# que no se pueden compartir entre piezas de topes distintos.
BANDAS = {
    "gemset_ring": ("band_gem", "bueno"),
    "haggler_ring": ("band_gem", "bueno"),
    "piglin_signet_ring": ("band_gem", "bueno"),
    "improved_gemset_ring": ("band_gem_thin", "fino"),
    "sharpshooter_loop": ("band_simple", "fino"),
    "stalwart_ring": ("band_stalwart", "fino"),
    "superior_gemset_ring": ("band_gem_superior", "supremo"),
    "barbed_band": ("band_barbed", "supremo"),
    "bane_ring": ("band_bane_ring", "supremo"),
    "tearstone_ring": ("band_tearstone", "supremo"),
    "simple_amulet": ("chain_simple_amulet", "bueno"),
    "rhinestone_amulet": ("chain_rhinestone", "supremo"),
    "amulet_of_protection": ("chain_amulet_of_protection", "supremo"),
}
# El dibujo de cada engarce. Uno por hueco, en orden.
ENGARCES = {
    "gemset_ring": ["gem_round"],
    "improved_gemset_ring": ["gem_pointy"],
    "superior_gemset_ring": ["gem_pointy", "gems_side"],
    "barbed_band": ["gem_band_barbed"],
    "stalwart_ring": ["gem_round"],
    "sharpshooter_loop": ["gem_pointy"],
    "bane_ring": ["skull_bane_ring"],
    "tearstone_ring": ["gem_tearstone"],
    "simple_amulet": ["gem_simple_amulet"],
    "rhinestone_amulet": ["gem_rhinestone_a", "gem_rhinestone_b", "gem_rhinestone_c"],
    "amulet_of_protection": ["gem_amulet_of_protection"],
}
# Lo que cuesta la banda de cada pieza, en unidades de metal.
COSTE_BANDA = {"bueno": 4, "fino": 6, "supremo": 6}


def escribe(ruta, datos):
    datos[MARCA] = "tools/joyeria.py"
    ruta.parent.mkdir(parents=True, exist_ok=True)
    ruta.write_text(json.dumps(datos, indent=2) + "\n")


def aplana_materiales(z):
    """Les quita el multiplicador a todos: ahora lo pone el metal, y eso lo calcula la forja."""
    salida = DATOS / "irons_jewelry/irons_jewelry/material"
    for viejo in salida.glob("*.json"):
        viejo.unlink()

    hechos = 0
    for nombre in z.namelist():
        if "/irons_jewelry/material/" not in nombre or not nombre.endswith(".json") or "/tags/" in nombre:
            continue

        clave = nombre.split("material/")[-1][:-5]
        if clave == "example":
            continue

        datos = json.loads(z.read(nombre))
        datos["quality"] = 1.0

        # El daño sale del sistema de atributos de Minecraft y pasa a una estadística de warMod, para
        # que **se sume** a fuerza y destreza en vez de multiplicarlas. Va en centésimas para que en la
        # joya se lea «+1,5» y no «+0,015».
        attr = datos.get("bonusParameters", {}).get("irons_jewelry:attribute")
        if attr and attr.get("attribute") == "minecraft:generic.attack_damage":
            attr["attribute"] = "warmod:dano_joyas"
            attr["operation"] = "add_value"
            attr["amount"] = round(attr["amount"] * 100, 3)

        # Las bases van después del cambio de atributo, para que las de daño se escriban ya en las
        # centésimas de warMod y no se multipliquen otra vez.
        base(clave, datos)

        escribe(salida / f"{clave.replace('/', '_')}.json", datos)
        hechos += 1

    return hechos



def base(clave, datos):
    """Le pone a la gema la base que le toca y deja sus `scalar` a cero.

    El `scalar` de Iron's Jewelry sumaba `base + calidad x scalar`, y al aplanar la calidad a 1 se había
    convertido en un sumando invisible: un `{base: 3, scalar: 1}` valía 4 fijo. A cero, la base es la base
    y todo el escalado lo hace la forja, en un solo sitio.
    """
    params = datos.get("bonusParameters", {})
    attr = params.get("irons_jewelry:attribute")
    if attr and clave in BASES:
        attr["amount"] = BASES[clave]

    accion = params.get("irons_jewelry:action", {}).get("action")
    if accion:
        for campo in ("amount", "strength", "radius", "maxCount", "minCount", "chance", "amplifier", "duration",
                      "tickDuration", "knockback_multiplier"):
            valor = accion.get(campo)
            if isinstance(valor, dict) and "scalar" in valor:
                valor["scalar"] = 0.0
                if campo in ("amount", "strength") and clave in ACCIONES:
                    valor["base"] = ACCIONES[clave]


def reescribe_piezas(z):
    """Un patrón por pieza: banda con su tope, y un engarce por hueco con lo que activa."""
    salida = DATOS / "irons_jewelry/irons_jewelry/pattern"
    partes_out = DATOS / "irons_jewelry/irons_jewelry/part"
    for carpeta in (salida, partes_out):
        if carpeta.exists():
            for viejo in carpeta.glob("*.json"):
                viejo.unlink()

    originales = {}
    for nombre in z.namelist():
        if "/irons_jewelry/pattern/" in nombre and nombre.endswith(".json") and "/tags/" not in nombre:
            originales[nombre.split("/")[-1][:-5]] = json.loads(z.read(nombre))
        if "/irons_jewelry/part/" in nombre and nombre.endswith(".json") and "/tags/" not in nombre:
            originales.setdefault("__partes__", {})[nombre.split("/")[-1][:-5]] = json.loads(z.read(nombre))

    partes_orig = originales.pop("__partes__", {})
    piezas = {**{k: v for k, v in ANILLOS.items()}, **{k: v for k, v in COLGANTES.items()}}
    hechas = 0

    for clave, (tope, engarces) in piezas.items():
        banda, tope_banda = BANDAS[clave]
        # La banda: manda el metal y no da ningún bono.
        parte_banda = dict(partes_orig[banda])
        parte_banda["allowedMaterials"] = f"#forja:metal_hasta_{tope_banda}"
        escribe(partes_out / f"{banda}.json", parte_banda)

        partes = [{"id": f"irons_jewelry:{banda}", "materialCost": COSTE_BANDA[tope_banda],
                   "drawOrder": 0, "bonuses": []}]

        for i, (que, recarga) in enumerate(engarces):
            dibujo = ENGARCES[clave][i]
            parte_gema = dict(partes_orig[dibujo])
            parte_gema["allowedMaterials"] = "#irons_jewelry:gem"
            escribe(partes_out / f"{dibujo}.json", parte_gema)

            bono = {"bonusType": f"irons_jewelry:{que}_bonus"}
            if recarga is not None:
                bono["cooldown"] = {"base": float(recarga), "scalar": 0.0}
            # La banda con púas se cobra su potencia en carne: al golpear, te pincha a ti también.
            if clave == "barbed_band":
                bono["parameterValue"] = {"irons_jewelry:action": {
                    "action": {"type": "irons_jewelry:apply_damage",
                               "amount": {"base": 1.0, "scalar": 0.5},
                               "damageType": "minecraft:thorns"},
                    "targetSelf": True}}

            partes.append({"id": f"irons_jewelry:{dibujo}", "materialCost": 1,
                           "drawOrder": i + 1, "bonuses": [bono]})

        # `unlockedByDefault` se copia: si falta, el mod lo da por verdadero y todos los patrones de
        # mazmorra saldrían sabidos de serie.
        escribe(salida / f"{clave}.json", {
            "type": originales[clave]["type"],
            "descriptionId": originales[clave]["descriptionId"],
            "parts": partes,
            "unlockedByDefault": originales[clave].get("unlockedByDefault", True),
            "qualityMultiplier": 1.0,
        })
        hechas += 1

    # Los de gema fija se quedan igual salvo el multiplicador aplanado.
    for clave in FIJOS:
        datos = dict(originales[clave])
        datos["qualityMultiplier"] = 1.0
        for p in datos.get("parts", []):
            for b in p.get("bonuses", []):
                b.pop("qualityMultiplier", None)
        escribe(salida / f"{clave}.json", datos)
        hechas += 1

    return hechas


def sin_los_simples():
    """Los anillos y colgantes sin engarce se quedan fuera: no tienen nada que hacer.

    No hace falta escribir nada para esto, y conviene decir por qué. Su etiqueta `default_patterns` **no la
    lee nadie** —está en sus datos pero ninguna clase la menciona—, así que pisarla no servía de nada. Lo que
    de verdad los deja fuera son dos cosas: la forja no reconoce un patrón sin engarce, así que no se puede
    forjar; y la pestaña de creativo solo ofrece plano de los que reconoce, así que no se puede aprender.
    Sin plano y sin forja, el patrón sigue en el registro pero es inalcanzable.
    """
    viejo = DATOS / "forja/tags/irons_jewelry/pattern/default_patterns.json"
    if viejo.exists():
        viejo.unlink()

    return len(FUERA)


def lingote_de_diamante():
    """El escalón fino es el lingote de diamante de la forja, que el mod no conoce.

    Es un material de joyería más, registrado en nuestro espacio. No lleva bonos: los metales solo
    multiplican, y de eso se encarga la forja.
    """
    escribe(DATOS / "forja/irons_jewelry/material/diamond_ingot.json", {
        "descriptionId": "material.forja.diamond_ingot",
        "ingredient": {"tag": "forja:ingots/diamond"},
        "paletteLocation": "irons_jewelry:palettes/diamond",
        "quality": 1.0,
        "bonusParameters": {},
    })



def sin_mesa_ni_aldeano():
    """Quita la mesa de joyería y al aldeano joyero, que ya no tienen trabajo.

    La mesa se queda sin receta, con una condición `neoforge:false` como el resto de las anulaciones del
    mod. Y al aldeano se le quita el sitio de trabajo: un aldeano coge oficio buscando su bloque en la
    etiqueta `acquirable_job_site`, y sin él no hay joyero. Se **quita esa entrada** en vez de reescribir la
    etiqueta entera, para no llevarse por delante los oficios que añadan otros mods.
    """
    escribe(DATOS / "irons_jewelry/recipe/jewelcrafting_station.json",
            {"neoforge:conditions": [{"type": "neoforge:false"}]})
    (DATOS / "minecraft/tags/point_of_interest_type").mkdir(parents=True, exist_ok=True)
    # `values` es obligatorio aunque esté vacío: sin él el códec de etiquetas se queja de que no hay claves.
    escribe(DATOS / "minecraft/tags/point_of_interest_type/acquirable_job_site.json",
            {"values": [], "remove": ["irons_jewelry:jeweler"]})
    return 2


# Lo que dice el libro y ya no es verdad. Su tooltip y sus páginas se arman con estas claves, así que
# reescribiéndolas cambia el libro entero sin tocarle una línea de código.
LIBRO_ES = {
    "block.irons_jewelry.jewelcrafting_station": "Mesa de joyería (sin uso)",
    "container.irons_jewelry.jewelcrafting_station": "Mesa de joyería (sin uso)",
    "entity.minecraft.villager.irons_jewelry.jeweler": "Aldeano (sin oficio)",
    "ui.irons_jewelry.quality": "Calidad de forja",
    "ui.irons_jewelry.quality.description":
        "La calidad no la pone el material: la pone la forja. %s no cambia cuánto rinde la pieza, solo qué "
        "hace. Lo que multiplica es el metal del aro más la calidad con la que se engarzó, y eso se decide a "
        "martillo.",
    "ui.irons_jewelry.primary_part": "Aro",
    "ui.irons_jewelry.primary_part_header": "Aro:",
    "ui.irons_jewelry.primary_part.description":
        "El metal del aro es el que decide cuánto rinde la joya: cobre y latón lo menos, netherita lo más. El "
        "patrón dice hasta dónde puedes subir.",
    "ui.irons_jewelry.primary_part.innate": "",
    "ui.irons_jewelry.artisan_scroll_description.unlocked":
        "El patrón %s se sabe de salida. Se forja en el yunque de forja, no en una mesa.",
    "ui.irons_jewelry.artisan_scroll_description.locked":
        "El patrón %s hay que aprenderlo: busca su plano en una mazmorra o en una incursión y dale clic "
        "derecho.",
    "ui.irons_jewelry.artisan_scroll_description.unknown":
        "No se sabe dónde encontrar este patrón.",
    "item.irons_jewelry.jewelcrafting_guide": "Joyería de forja",
    "item.irons_jewelry.jewelcrafting_guide.description": "Aros, gemas y martillo",
}
LIBRO_EN = {
    "block.irons_jewelry.jewelcrafting_station": "Jewelcrafting Station (unused)",
    "container.irons_jewelry.jewelcrafting_station": "Jewelcrafting Station (unused)",
    "entity.minecraft.villager.irons_jewelry.jeweler": "Villager (no profession)",
    "ui.irons_jewelry.quality": "Forge quality",
    "ui.irons_jewelry.quality.description":
        "Quality does not come from the material: it comes from the forge. %s does not change how much the "
        "piece yields, only what it does. The multiplier is the band's metal plus the quality it was set "
        "with, and that is decided at the anvil.",
    "ui.irons_jewelry.primary_part": "Band",
    "ui.irons_jewelry.primary_part_header": "Band:",
    "ui.irons_jewelry.primary_part.description":
        "The band's metal decides how much the piece yields: copper and brass the least, netherite the most. "
        "The pattern sets how high you may go.",
    "ui.irons_jewelry.primary_part.innate": "",
    "ui.irons_jewelry.artisan_scroll_description.unlocked":
        "The %s pattern is known from the start. It is forged at the forge anvil, not at a station.",
    "ui.irons_jewelry.artisan_scroll_description.locked":
        "The %s pattern must be learned: find its plan in a dungeon or a raid and right-click it.",
    "ui.irons_jewelry.artisan_scroll_description.unknown":
        "There is no known way to find this pattern.",
    "item.irons_jewelry.jewelcrafting_guide": "Forged Jewelry",
    "item.irons_jewelry.jewelcrafting_guide.description": "Bands, gems and hammer",
}

# Los nombres de las joyas en español: el mod solo los trae en inglés. Los `.item` son el nombre de la joya
# hecha y reciben los materiales de sus partes, en el orden del patrón (el aro primero); se numeran
# siempre porque en español el material va detrás.
NOMBRES_ES = {
    "item.irons_jewelry.ring": "Anillo",
    "item.irons_jewelry.necklace": "Colgante",
    "item.irons_jewelry.invalid_jewelry": "Joya no válida",
    "item.irons_jewelry.recipe": "Plano de joyero",
    "item.irons_jewelry.ruby": "Rubí",
    "item.irons_jewelry.sapphire": "Zafiro",
    "item.irons_jewelry.topaz": "Topacio",
    "item.irons_jewelry.moonstone": "Piedra lunar",
    "item.irons_jewelry.peridot": "Peridoto",
    "item.irons_jewelry.onyx": "Ónice",
    "item.irons_jewelry.garnet": "Granate",
    "pattern.irons_jewelry.simple_band": "Anillo sencillo",
    "pattern.irons_jewelry.simple_band.item": "Anillo sencillo de %1$s",
    "pattern.irons_jewelry.effect_on_hit_ring": "Anillo de respuesta",
    "pattern.irons_jewelry.effect_on_hit_ring.item": "Anillo de respuesta de %1$s",
    "pattern.irons_jewelry.gemset_ring": "Anillo de engarce",
    "pattern.irons_jewelry.gemset_ring.item": "Anillo de %1$s",
    "pattern.irons_jewelry.improved_gemset_ring": "Anillo de engarce mejorado",
    "pattern.irons_jewelry.improved_gemset_ring.item": "Anillo mejorado de %1$s",
    "pattern.irons_jewelry.superior_gemset_ring": "Anillo de engarce superior",
    "pattern.irons_jewelry.superior_gemset_ring.item": "Anillo superior de %1$s y %2$s",
    "pattern.irons_jewelry.tearstone_ring": "Anillo de lágrima",
    "pattern.irons_jewelry.tearstone_ring.item": "Anillo de lágrima de %1$s",
    "pattern.irons_jewelry.stoneplate_ring": "Anillo de placa de piedra",
    "pattern.irons_jewelry.stoneplate_ring.item": "Anillo de placa de piedra de %1$s",
    "pattern.irons_jewelry.piglin_signet_ring": "Sello piglin",
    "pattern.irons_jewelry.piglin_signet_ring.item": "Sello piglin",
    "pattern.irons_jewelry.sharpshooter_loop": "Aro del tirador",
    "pattern.irons_jewelry.sharpshooter_loop.item": "Aro del tirador de %1$s",
    "pattern.irons_jewelry.stalwart_ring": "Anillo del firme",
    "pattern.irons_jewelry.stalwart_ring.item": "Anillo del firme de %1$s",
    "pattern.irons_jewelry.simple_chain": "Cadena sencilla",
    "pattern.irons_jewelry.simple_chain.item": "Cadena de %1$s",
    "pattern.irons_jewelry.simple_amulet": "Amuleto sencillo",
    "pattern.irons_jewelry.simple_amulet.item": "Amuleto de %1$s",
    "pattern.irons_jewelry.amulet_of_protection": "Amuleto de protección",
    "pattern.irons_jewelry.amulet_of_protection.item": "Amuleto de protección de %1$s",
    "pattern.irons_jewelry.barbed_band": "Aro de púas",
    "pattern.irons_jewelry.barbed_band.item": "Aro de púas de %2$s",
    "pattern.irons_jewelry.stonehewn_band": "Aro tallado en piedra",
    "pattern.irons_jewelry.stonehewn_band.item": "Aro tallado de %1$s",
    "pattern.irons_jewelry.haggler_ring": "Anillo del regateo",
    "pattern.irons_jewelry.haggler_ring.item": "Anillo del regateo de %2$s",
    "pattern.irons_jewelry.bane_ring": "Anillo de la perdición",
    "pattern.irons_jewelry.bane_ring.item": "Anillo de la perdición de %1$s",
    "pattern.irons_jewelry.rhinestone_amulet": "Amuleto de estrás",
    "pattern.irons_jewelry.rhinestone_amulet.item": "Amuleto de estrás de %1$s, %2$s y %3$s",
    "material.irons_jewelry.iron": "hierro",
    "material.irons_jewelry.gold": "oro",
    "material.irons_jewelry.diamond": "diamante",
    "material.irons_jewelry.amethyst": "amatista",
    "material.irons_jewelry.lapis": "lapislázuli",
    "material.irons_jewelry.silver": "plata",
    "material.irons_jewelry.copper": "cobre",
    "material.irons_jewelry.netherite": "netherita",
    "material.irons_jewelry.emerald": "esmeralda",
    "material.irons_jewelry.ruby": "rubí",
    "material.irons_jewelry.sapphire": "zafiro",
    "material.irons_jewelry.onyx": "ónice",
    "material.irons_jewelry.topaz": "topacio",
    "material.irons_jewelry.moonstone": "piedra lunar",
    "material.irons_jewelry.peridot": "peridoto",
    "material.irons_jewelry.platinum": "platino",
    "material.irons_jewelry.brass": "latón",
    "material.irons_jewelry.bronze": "bronce",
    "material.irons_jewelry.allthemodium": "allthemodium",
    "material.irons_jewelry.vibranium": "vibranio",
    "material.irons_jewelry.unobtainium": "unobtainium",
    "material.irons_jewelry.garnet": "granate",
    "part.irons_jewelry.band_simple": "Aro",
    "part.irons_jewelry.band_gem": "Aro",
    "part.irons_jewelry.band_gem_thin": "Aro",
    "part.irons_jewelry.band_gem_superior": "Aro mejorado",
    "part.irons_jewelry.gem_pointy": "Gema",
    "part.irons_jewelry.gem_round": "Gema",
    "part.irons_jewelry.gems_side": "Gemas laterales",
    "part.irons_jewelry.gem_tearstone": "Gema",
    "part.irons_jewelry.band_tearstone": "Aro",
    "part.irons_jewelry.gem_stoneplate": "Gema",
    "part.irons_jewelry.band_stoneplate": "Aro",
    "part.irons_jewelry.piglin_signet": "Sello piglin",
    "part.irons_jewelry.piglin_signet_band": "Aro",
    "part.irons_jewelry.band_stalwart": "Aro del firme",
    "part.irons_jewelry.chain_simple": "Cadena",
    "part.irons_jewelry.chain_simple_amulet": "Cadena",
    "part.irons_jewelry.gem_simple_amulet": "Gema",
    "part.irons_jewelry.chain_amulet_of_protection": "Cadena",
    "part.irons_jewelry.gem_amulet_of_protection": "Gema",
    "part.irons_jewelry.gem_band_barbed": "Gema",
    "part.irons_jewelry.band_barbed": "Aro de púas",
    "part.irons_jewelry.stonehewn_band": "Aro",
    "part.irons_jewelry.haggler_stone": "Piedra del regateo",
    "part.irons_jewelry.band_bane_ring": "Aro",
    "part.irons_jewelry.skull_bane_ring": "Calavera",
    "part.irons_jewelry.chain_rhinestone": "Cadena",
    "part.irons_jewelry.gem_rhinestone_a": "Estrás",
    "part.irons_jewelry.gem_rhinestone_b": "Estrás",
    "part.irons_jewelry.gem_rhinestone_c": "Estrás",
}

# De dónde sale cada patrón, ahora que no hay joyero ni cofres del mod.
ORIGEN_ES = "Este plano es botín de mazmorra o de incursión."
ORIGEN_EN = "This pattern is dungeon or raid loot."
# Los de serie no salen de ningún sitio: se saben desde el principio.
DE_SERIE_ES = "Este patrón se sabe desde el principio."
DE_SERIE_EN = "This pattern is known from the start."


def reescribe_libro(z):
    """Reescribe los textos del libro de joyería para que digan lo que pasa ahora.

    Se escriben **solo las claves que cambian**, no una copia de su fichero: un lang que no trae una clave
    cae al del mod, y el del mod carga antes que el nuestro. Así su inglés sigue siendo el suyo y no se queda
    congelado aquí el día que lo corrijan.
    """
    originales = json.loads(z.read("assets/irons_jewelry/lang/en_us.json"))
    guias = [k for k in originales if k.startswith("pattern.irons_jewelry.") and k.endswith(".guide")]

    # Los de serie, sacados de sus datos: `unlockedByDefault` vale verdadero si no viene.
    de_serie = set()
    for nombre in z.namelist():
        if "/irons_jewelry/pattern/" in nombre and nombre.endswith(".json") and "/tags/" not in nombre:
            if json.loads(z.read(nombre)).get("unlockedByDefault", True):
                de_serie.add(nombre.split("/")[-1][:-5])

    hechas = 0
    for idioma, nuevas, origen, serie in (
        ("es_es", {**NOMBRES_ES, **LIBRO_ES}, ORIGEN_ES, DE_SERIE_ES),
        ("en_us", LIBRO_EN, ORIGEN_EN, DE_SERIE_EN),
    ):
        textos = dict(nuevas)
        # Todos los patrones salen ahora del mismo sitio, y ninguno del joyero.
        for clave in guias:
            patron = clave[len("pattern.irons_jewelry."):-len(".guide")]
            textos[clave] = serie if patron in de_serie else origen

        ruta = RAIZ / f"src/main/resources/assets/irons_jewelry/lang/{idioma}.json"
        ruta.parent.mkdir(parents=True, exist_ok=True)
        ruta.write_text(json.dumps(textos, ensure_ascii=False, indent=2) + "\n")
        hechas += 1

    return hechas


def main():
    jar = next(MODS.glob("irons_jewelry-*.jar"), None)
    if jar is None:
        sys.exit(f"No encuentro Iron's Jewelry en {MODS}")

    topes = etiquetas_de_metal()
    lingote_de_diamante()
    with zipfile.ZipFile(jar) as z:
        materiales = aplana_materiales(z)
        piezas = reescribe_piezas(z)

    fuera = sin_los_simples()
    quitados = sin_mesa_ni_aldeano()
    with zipfile.ZipFile(jar) as z:
        libro = reescribe_libro(z)
    print(f"{topes} topes de metal, {materiales} materiales aplanados, {piezas} piezas reescritas, "
          f"{fuera} sin engarce retiradas")
    print(f"bases puestas a {len(BASES)} gemas y habilidades rebajadas en {len(ACCIONES)}")
    print(f"{quitados} cosas retiradas (mesa y oficio de joyero) y el libro reescrito en {libro} idiomas")


if __name__ == "__main__":
    main()
