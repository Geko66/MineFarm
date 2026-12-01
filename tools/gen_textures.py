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


if __name__ == "__main__":
    write_png(ROOT / "textures/item/blueprint_sugar_cane.png", blueprint((120, 200, 90, 255), (70, 150, 60, 255)))
    write_png(ROOT / "textures/item/blueprint_melon.png", blueprint((110, 170, 50, 255), (40, 100, 30, 255)))
    write_png(ROOT / "textures/item/blueprint_pumpkin.png", blueprint((230, 140, 30, 255), (180, 95, 20, 255)))
    for name, accent, dark in (("kelp", (60, 140, 70, 255), (30, 90, 40, 255)), ("bamboo", (150, 200, 60, 255), (90, 140, 30, 255)),
                               ("chicken", (240, 235, 220, 255), (200, 60, 40, 255)), ("iron", (215, 215, 215, 255), (150, 150, 150, 255)),
                               ("mob_tower", (80, 120, 60, 255), (40, 40, 40, 255)), ("gold", (250, 210, 60, 255), (200, 150, 20, 255)),
                               ("enderman", (40, 160, 140, 255), (20, 20, 30, 255)),
                               ("villager_carrots", (240, 140, 30, 255), (60, 150, 40, 255)),
                               ("villager_potatoes", (200, 160, 90, 255), (120, 90, 50, 255)),
                               ("villager_wheat", (220, 190, 80, 255), (160, 130, 40, 255)),
                               ("villager_breeder", (180, 120, 90, 255), (90, 60, 40, 255))):
        write_png(ROOT / f"textures/item/blueprint_{name}.png", blueprint(accent, dark))
    write_png(ROOT / "textures/block/farm_builder_side.png", builder_side())
    write_png(ROOT / "textures/block/farm_builder_top.png", builder_top())
    write_png(ROOT / "icon.png", builder_top())
    print("texturas generadas en", ROOT)
