#!/usr/bin/env python3
"""Fabrica los escenarios de las animaciones de ponder.

Un escenario de ponder es una estructura de Minecraft, el mismo formato del bloque de estructuras:
tamaño, paleta de estados y lista de bloques, todo en NBT comprimido. Se escriben aquí a mano en vez de
construirlos en el juego y exportarlos, para que queden en el repositorio como código y no como un
archivo binario que nadie sabe de dónde salió.

    python3 tools/ponder_escenarios.py
"""
import gzip
import struct
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/forja/ponder"
DATA_VERSION = 3955  # 1.21.1


# --- Escritura de NBT ----------------------------------------------------------------------------

def _cadena(texto):
    b = texto.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def _valor(v):
    """Devuelve (tipo, bytes) de un valor de Python, adivinando el tipo de NBT que le toca."""
    if isinstance(v, str):
        return 8, _cadena(v)
    if isinstance(v, bool):
        return 1, struct.pack(">b", 1 if v else 0)
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, dict):
        return 10, _compuesto(v)
    if isinstance(v, list):
        if not v:
            return 9, struct.pack(">bi", 0, 0)
        tipos = {_valor(x)[0] for x in v}
        assert len(tipos) == 1, f"una lista de NBT no puede mezclar tipos: {tipos}"
        t = tipos.pop()
        return 9, struct.pack(">bi", t, len(v)) + b"".join(_valor(x)[1] for x in v)
    raise TypeError(type(v))


def _compuesto(d):
    out = b""
    for clave, v in d.items():
        t, b = _valor(v)
        out += struct.pack(">b", t) + _cadena(clave) + b
    return out + b"\x00"


def escribir(ruta, raiz):
    ruta.write_bytes(gzip.compress(struct.pack(">b", 10) + _cadena("") + _compuesto(raiz)))


# --- Construcción de escenarios ------------------------------------------------------------------

class Escenario:
    def __init__(self, ancho, alto, fondo):
        self.tamano = [ancho, alto, fondo]
        self.paleta = []
        self.bloques = []

    def _estado(self, nombre, props=None):
        entrada = {"Name": nombre}
        if props:
            entrada["Properties"] = props
        if entrada not in self.paleta:
            self.paleta.append(entrada)
        return self.paleta.index(entrada)

    def pon(self, x, y, z, nombre, props=None):
        self.bloques.append({"pos": [x, y, z], "state": self._estado(nombre, props)})

    def llena(self, x0, y0, z0, x1, y1, z1, nombre, props=None):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.pon(x, y, z, nombre, props)

    def guarda(self, nombre):
        escribir(OUT / f"{nombre}.nbt", {
            "size": self.tamano,
            "palette": self.paleta,
            "blocks": self.bloques,
            "entities": [],
            "DataVersion": DATA_VERSION,
        })


LADRILLOS = "minecraft:bricks"


def fragua():
    """La fragua con su lava y su chimenea entera, de las que ponen la netherita al rojo."""
    e = Escenario(5, 8, 5)
    e.llena(0, 0, 0, 4, 0, 4, "minecraft:stone")          # la peana
    e.llena(0, 1, 0, 4, 1, 4, "minecraft:stone")
    e.pon(2, 1, 2, "minecraft:lava", {"level": "0"})       # la lava, justo debajo
    e.pon(2, 2, 2, "forja:hearth", {"facing": "north"})    # mirando a la cámara, para que se vea la boca

    # La fila de la fragua lleva ladrillos a los lados y detrás; el frente se deja libre.
    for x, z in ((1, 2), (3, 2), (2, 3)):
        e.pon(x, 2, z, LADRILLOS)

    # Y encima, cinco filas de anillo con el hueco en medio: seis en total con la de la fragua.
    for y in range(3, 8):
        for x, z in ((1, 2), (3, 2), (2, 1), (2, 3)):
            e.pon(x, y, z, LADRILLOS)

    e.guarda("fragua")


def blaze_negro():
    """Un quemador con su basin y su prensa, para contar lo del aceite."""
    e = Escenario(5, 5, 5)
    e.llena(0, 0, 0, 4, 0, 4, "minecraft:stone")
    e.pon(2, 1, 2, "create:blaze_burner", {"blaze": "seething"})
    e.pon(2, 2, 2, "create:basin")
    e.pon(2, 4, 2, "create:mechanical_press", {"facing": "east"})
    e.pon(3, 4, 2, "create:shaft", {"axis": "x"})
    e.pon(4, 4, 2, "create:creative_motor", {"facing": "west"})
    e.guarda("blaze_negro")


def yunque():
    """La fragua y el yunque juntos, que es el recorrido de un lingote."""
    e = Escenario(5, 3, 5)
    e.llena(0, 0, 0, 4, 0, 4, "minecraft:stone")
    e.llena(0, 1, 0, 4, 1, 4, "minecraft:stone")
    e.pon(1, 1, 2, "minecraft:lava", {"level": "0"})
    e.pon(1, 2, 2, "forja:hearth", {"facing": "north"})
    e.pon(3, 2, 2, "forja:anvil")
    e.guarda("yunque")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    fragua()
    blaze_negro()
    yunque()
    print(f"escenarios en {OUT.relative_to(OUT.parents[4])}")


if __name__ == "__main__":
    main()
