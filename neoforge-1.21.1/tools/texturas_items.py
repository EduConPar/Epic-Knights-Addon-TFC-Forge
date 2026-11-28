#!/usr/bin/env python3
"""Dibuja a mano las texturas propias del mod, en el estilo de Minecraft.

Las de las cabezas y los lingotes salen de TerraFirmaCraft (ver texturas_tfc.py); estas son nuestras y
se dibujan aquí píxel a píxel, con contorno oscuro y tres tonos por material, para que no desentonen al
lado de las otras.

    python3 tools/texturas_items.py
"""
from pathlib import Path

from texturas_tfc import escribir

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/forja/textures/item"

BRASA = [
    "................",
    "................",
    ".....kkkkk......",
    "....kaaaabk.....",
    "...kaaabbbbk....",
    "..kaaabyybbbk...",
    "..kaabbyoybbck..",
    ".kaabbyoowybbck.",
    ".kaabbyoowybbck.",
    ".kaabbbyyybbbck.",
    "..kabbbbbbbbck..",
    "..kkabbbbbbckk..",
    "...kkbbbbbckk...",
    ".....kkkkk......",
    "................",
    "................",
]

ACEITE = [
    "................",
    "......kcck......",
    "......kcck......",
    "......knnk......",
    "......knnk......",
    ".....kgssgk.....",
    "....kgssssgk....",
    "...kgsoooosgk...",
    "...kgsowoosgk...",
    "...kgsoooosgk...",
    "...kgsoooosgk...",
    "...kgsoooosgk...",
    "...kgsoooosgk...",
    "...kgssssssgk...",
    "...kkkkkkkkkk...",
    "................",
]

# La hoja en blanco de un plano: pergamino con borde y dos dobleces. Encima va la cabeza, que la pinta
# PlanSprites al cargar el atlas a partir del arma de verdad.
PLANO = [
    "................",
    ".kkkkkkkkkkkkkk.",
    ".kbppppppppppbk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kpwwwwwwwwwwpk.",
    ".kbppppppppppbk.",
    ".kkkkkkkkkkkkkk.",
    "................",
]

HOLLIN = {
    "k": (0x17, 0x12, 0x0F),   # contorno
    "a": (0x50, 0x42, 0x38),   # ceniza clara, arriba a la izquierda
    "b": (0x38, 0x2D, 0x25),   # cuerpo
    "c": (0x24, 0x1B, 0x15),   # sombra, abajo a la derecha
}
BRASA_VIVA = {**HOLLIN, "y": (0xC2, 0x41, 0x0C), "o": (0xF9, 0x73, 0x16), "w": (0xFD, 0xE6, 0x8A)}
BRASA_FRIA = {**HOLLIN, "y": (0x3F, 0x35, 0x2D), "o": (0x4B, 0x40, 0x36), "w": (0x5C, 0x4F, 0x43)}

ACEITE_NEGRO = {
    "k": (0x0E, 0x0D, 0x14),   # contorno
    "c": (0x7A, 0x52, 0x30),   # corcho
    "n": (0x3A, 0x3F, 0x52),   # cuello
    "g": (0x4E, 0x54, 0x68),   # canto del vidrio
    "s": (0x6E, 0x75, 0x91),   # brillo del vidrio
    "o": (0x17, 0x14, 0x22),   # el aceite
    "w": (0x3B, 0x2F, 0x55),   # su reflejo
}

PERGAMINO = {
    "k": (0x2B, 0x23, 0x18),   # contorno
    "b": (0x6B, 0x5A, 0x3E),   # esquina
    "p": (0x8C, 0x78, 0x54),   # canto
    "w": (0xD9, 0xC8, 0xA0),   # la hoja
}


# Un aro con el engarce abierto: lo que sale del yunque antes de meterle la piedra. El hueco se deja
# transparente a propósito, que es lo que se ve de un engarce sin piedra: el aire del otro lado.
ARO = [
    "................",
    "................",
    ".....kkkkkk.....",
    "....kbwwwwbk....",
    "...kbw....wbk...",
    "...kw......wk...",
    "..kbw......wbk..",
    "..kw........wk..",
    "..kw........wk..",
    "..kbw......wbk..",
    "...kw......wk...",
    "...kbw....wbk...",
    "....kbwwwwbk....",
    ".....kkkkkk.....",
    "................",
    "................",
]

ORO_VIEJO = {
    "k": (0x2B, 0x23, 0x18),   # contorno
    "b": (0x8C, 0x6A, 0x24),   # sombra del metal
    "w": (0xD9, 0xB0, 0x4A),   # el metal
}


def pintar(forma, paleta):
    for i, fila in enumerate(forma):
        assert len(fila) == 16, f"la fila {i} mide {len(fila)}, no 16"
    return [[(*paleta[c], 255) if c != "." else (0, 0, 0, 0) for c in fila] for fila in forma]


def main():
    escribir(OUT / "forge_ember.png", pintar(BRASA, BRASA_VIVA))
    escribir(OUT / "incomplete_ember.png", pintar(BRASA, BRASA_FRIA))
    escribir(OUT / "forge_oil.png", pintar(ACEITE, ACEITE_NEGRO))
    escribir(OUT / "plan.png", pintar(PLANO, PERGAMINO))
    escribir(OUT / "jewel_blank.png", pintar(ARO, ORO_VIEJO))
    print("brasa, brasa fría, aceite, hoja de plano y aro de joya dibujados")


if __name__ == "__main__":
    main()
