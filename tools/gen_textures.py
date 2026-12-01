"""Genera las texturas 16x16 del mod (solo biblioteca estándar). Uso: python tools/gen_textures.py"""
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/farmbuilder"


def write_png(path: Path, pixels, size=16):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *pixels[y][x]) for x in range(size)) for y in range(size))

    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def canvas(size=16, color=(0, 0, 0, 0)):
    return [[color for _ in range(size)] for _ in range(size)]


def blueprint(accent, accent_dark, size=16):
    """Papel azul de plano con cuadrícula y un icono del cultivo en el centro."""
    px = canvas(size)
    paper, grid, edge = (52, 98, 170, 255), (90, 140, 205, 255), (26, 56, 110, 255)
    for y in range(2, 14):
        for x in range(1, 15):
            px[y][x] = grid if (x % 4 == 0 or y % 4 == 0) else paper
    for x in range(1, 15):
        px[2][x] = px[13][x] = edge
    for y in range(2, 14):
        px[y][1] = px[y][14] = edge
    for x in (2, 13):  # rollos del plano
        px[1][x] = px[14][x] = (225, 225, 210, 255)
    for y in range(5, 11):
        for x in range(5, 11):
            px[y][x] = accent_dark if (x + y) % 3 == 0 else accent
    for x in range(5, 11):
        px[5][x] = (235, 240, 255, 255)
    return px


def builder_side(size=16):
    px = canvas(size)
    for y in range(size):
        for x in range(size):
            px[y][x] = (118, 118, 124, 255) if (x * 7 + y * 3) % 5 else (104, 104, 110, 255)
    for i in range(size):
        px[0][i] = px[15][i] = px[i][0] = px[i][15] = (60, 60, 66, 255)
    for y in range(4, 12):  # ventana con plano azul
        for x in range(4, 12):
            px[y][x] = (52, 98, 170, 255) if (x % 3 and y % 3) else (90, 140, 205, 255)
    for x in range(4, 12):
        px[3][x] = px[12][x] = (200, 160, 60, 255)
    return px


def builder_top(size=16):
    px = builder_side(size)
    for y in range(4, 12):
        for x in range(4, 12):
            px[y][x] = (170, 40, 40, 255) if (x in (7, 8) or y in (7, 8)) else (130, 130, 136, 255)
    return px


def build_chest(top=False, size=16):
    """Cofre de obra: madera con flejes de hierro y una placa azul de plano."""
    px = canvas(size)
    for y in range(size):
        for x in range(size):
            plank = (150, 108, 60, 255) if (y // 4) % 2 == 0 else (136, 96, 52, 255)
            px[y][x] = plank if (x * 5 + y) % 9 else (120, 84, 44, 255)
    for i in range(size):
        px[0][i] = px[15][i] = px[i][0] = px[i][15] = (90, 90, 96, 255)
        if not top:
            px[7][i] = (110, 110, 118, 255)
    for y in range(5, 11):
        for x in range(5, 11):
            px[y][x] = (52, 98, 170, 255) if (x + y) % 3 else (90, 140, 205, 255)
    if not top:
        px[8][7] = px[8][8] = (230, 200, 70, 255)  # cerradura
    return px


def farm_book(size=16):
    """Libro verde con un brote dorado en la tapa."""
    px = canvas(size)
    for y in range(2, 15):
        for x in range(3, 13):
            px[y][x] = (46, 120, 60, 255)
    for y in range(2, 15):
        px[y][3] = (30, 80, 40, 255)
        px[y][12] = (235, 225, 200, 255)  # páginas
    for x in range(3, 13):
        px[2][x] = px[14][x] = (30, 80, 40, 255)
    for (x, y) in ((8, 11), (8, 10), (8, 9), (7, 8), (9, 8), (6, 7), (10, 7), (8, 8), (8, 7), (8, 6)):
        px[y][x] = (240, 200, 60, 255)
    return px


def minion(size=32):
    """Textura del minion (32×32) con el despliegue UV de su modelo: cabeza 6×6×6 en (0,0), cuerpo 4×4×3 en (0,12),
    alas 6×6 en (14,12) y (14,18)."""
    px = canvas(size)
    skin, helmet, eye, suit, wing = (240, 200, 160, 255), (245, 200, 40, 255), (30, 30, 40, 255), (60, 110, 200, 255), (235, 245, 255, 200)
    for y in range(0, 12):  # cabeza
        for x in range(0, 24):
            px[y][x] = skin
    for y in range(0, 6):   # arriba y abajo de la cabeza: casco
        for x in range(6, 18):
            px[y][x] = helmet
    for x in range(0, 24):  # banda del casco alrededor
        px[6][x] = helmet
        px[7][x] = helmet
    for (x, y) in ((7, 9), (10, 9)):  # ojos en la cara (frente: x 6..11, y 6..11)
        px[y][x] = eye
        px[y][x + 1] = eye
    px[11][8] = px[11][9] = (200, 120, 110, 255)
    for y in range(12, 19):  # cuerpo
        for x in range(0, 14):
            px[y][x] = suit
    for y in range(12, 24):  # alas
        for x in range(14, 26):
            px[y][x] = wing if (x + y) % 5 else (200, 220, 240, 220)
    return px


if __name__ == "__main__":
    write_png(ROOT / "textures/block/farm_builder_side.png", builder_side())
    write_png(ROOT / "textures/block/farm_builder_top.png", builder_top())
    write_png(ROOT / "textures/block/build_chest_side.png", build_chest())
    write_png(ROOT / "textures/block/build_chest_top.png", build_chest(top=True))
    write_png(ROOT / "textures/item/farm_book.png", farm_book())
    write_png(ROOT / "textures/entity/minion.png", minion(), size=32)
    write_png(ROOT / "icon.png", builder_top())
    print("texturas generadas en", ROOT)
