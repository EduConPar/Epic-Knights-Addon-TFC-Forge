#!/usr/bin/env python3
"""Baja de TerraFirmaCraft las texturas que usa este mod y las prepara.

- Cabezas de arma: una por forma, pasadas a gris claro para teñirlas del color de su metal en el
  juego (ForjaClient). TFC dibuja una por metal; aquí basta una por forma.
- Lingote y lingote doble de diamante: el de plata de TFC teñido de color diamante.

Sin dependencias: lee y escribe PNG a mano (zlib + filtros de línea).

    python3 tools/texturas_tfc.py
"""
import struct
import urllib.request
import zlib
from pathlib import Path

BASE = "https://raw.githubusercontent.com/TerraFirmaCraft/TerraFirmaCraft/1.21.x/src/main/resources/assets/tfc/textures/item/metal"
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/forja/textures/item"

FORMAS = {
    "knife": "knife_blade", "sword": "sword_blade", "greatsword": "sword_blade",
    "mace": "mace_head", "hammer": "hammer_head", "axe": "axe_head", "javelin": "javelin_head",
}
DIAMANTE = (0x6F, 0xE3, 0xD9)


def leer(datos):
    assert datos[:8] == b"\x89PNG\r\n\x1a\n"
    pos, idat, paleta, trns = 8, b"", None, None
    while pos < len(datos):
        largo, = struct.unpack(">I", datos[pos:pos + 4]); tipo = datos[pos + 4:pos + 8]
        cuerpo = datos[pos + 8:pos + 8 + largo]; pos += 12 + largo
        if tipo == b"IHDR":
            w, h, prof, color, _, _, entrelazado = struct.unpack(">IIBBBBB", cuerpo)
            assert prof == 8 and entrelazado == 0, "solo PNG de 8 bits sin entrelazar"
        elif tipo == b"PLTE":
            paleta = [tuple(cuerpo[i:i + 3]) for i in range(0, len(cuerpo), 3)]
        elif tipo == b"tRNS":
            trns = cuerpo
        elif tipo == b"IDAT":
            idat += cuerpo
    canales = {6: 4, 2: 3, 3: 1, 0: 1, 4: 2}[color]
    crudo = zlib.decompress(idat); ancho = w * canales; filas = []; previa = bytearray(ancho); i = 0
    for _ in range(h):
        filtro = crudo[i]; linea = bytearray(crudo[i + 1:i + 1 + ancho]); i += 1 + ancho
        for x in range(ancho):
            a = linea[x - canales] if x >= canales else 0; b = previa[x]; c = previa[x - canales] if x >= canales else 0
            if filtro == 1: linea[x] = (linea[x] + a) & 255
            elif filtro == 2: linea[x] = (linea[x] + b) & 255
            elif filtro == 3: linea[x] = (linea[x] + (a + b) // 2) & 255
            elif filtro == 4:
                p = a + b - c; pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                linea[x] = (linea[x] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        filas.append(linea); previa = linea
    px = []
    for linea in filas:
        fila = []
        for x in range(w):
            v = linea[x * canales:(x + 1) * canales]
            if color == 6: fila.append(tuple(v))
            elif color == 2: fila.append((v[0], v[1], v[2], 255))
            elif color == 3:
                r, g, b = paleta[v[0]]; alfa = trns[v[0]] if trns and v[0] < len(trns) else 255
                fila.append((r, g, b, alfa))
            elif color == 0: fila.append((v[0], v[0], v[0], 255))
            elif color == 4: fila.append((v[0], v[0], v[0], v[1]))
        px.append(fila)
    return px


def escribir(ruta, px):
    h, w = len(px), len(px[0])
    crudo = b"".join(b"\x00" + b"".join(struct.pack("4B", *p) for p in fila) for fila in px)
    def trozo(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    ruta.write_bytes(b"\x89PNG\r\n\x1a\n" + trozo(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + trozo(b"IDAT", zlib.compress(crudo, 9)) + trozo(b"IEND", b""))


def gris_claro(px):
    """Luminancia estirada hasta el blanco: el tinte del metal multiplica, y así no queda oscuro."""
    lum = [0.299 * r + 0.587 * g + 0.114 * b for fila in px for r, g, b, a in fila if a > 0]
    alto = max(lum) or 1
    return [[(int(v), int(v), int(v), a) if a else (0, 0, 0, 0)
             for r, g, b, a in fila
             for v in [min(255, (0.299 * r + 0.587 * g + 0.114 * b) * 255 / alto)]] for fila in px]


def tenir(px, color):
    return [[(p[0] * color[0] // 255, p[1] * color[1] // 255, p[2] * color[2] // 255, p[3]) for p in fila]
            for fila in gris_claro(px)]


def bajar(ruta):
    with urllib.request.urlopen(f"{BASE}/{ruta}") as r:
        return leer(r.read())


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for forma, tfc in FORMAS.items():
        escribir(OUT / f"head_{forma}.png", gris_claro(bajar(f"{tfc}/wrought_iron.png")))
        print("cabeza", forma, "<-", tfc)
    escribir(OUT / "diamond_ingot.png", tenir(bajar("ingot/silver.png"), DIAMANTE))
    escribir(OUT / "double_diamond_ingot.png", tenir(bajar("double_ingot/silver.png"), DIAMANTE))
    print("lingotes de diamante")


if __name__ == "__main__":
    main()
