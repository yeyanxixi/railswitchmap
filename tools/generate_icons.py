#!/usr/bin/env python3
"""Generates the RailSwitch Map icon assets.

Outputs (relative to the project root):
  src/main/resources/assets/railswitchmap/textures/gui/switch_icons.png   64x64 atlas
  src/main/resources/icon.png                                            128x128 mod logo
Pass --preview to additionally write build/icon_preview.png (8x upscaled atlas).

The atlas is a 64x64 sheet of 16x16 cells:
  columns 0..2 : switch with the straight / left / right route selected
  row 0        : andesite (manual) switch
  row 1        : brass (automatic) switch
  cell (3, 0)  : padlock overlay for switches locked by redstone

Pure standard library (no Pillow required).
"""

import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ATLAS_PATH = os.path.join(RES, "assets", "railswitchmap", "textures", "gui", "switch_icons.png")
LOGO_PATH = os.path.join(RES, "icon.png")

TRANSPARENT = (0, 0, 0, 0)


def hex_rgba(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


OUTLINE = hex_rgba("#1d2124")
ACTIVE = hex_rgba("#ffffff")
ACTIVE_SHADE = hex_rgba("#cfd4d8")
INACTIVE = hex_rgba("#565d63")
INACTIVE_SHADE = hex_rgba("#434a4f")

PALETTES = {
    # row 0: andesite (stone grey)
    "andesite": {
        "light": hex_rgba("#a7aeb3"),
        "mid": hex_rgba("#868d92"),
        "dark": hex_rgba("#666c71"),
        "rim": hex_rgba("#c6cccf"),
    },
    # row 1: brass (warm gold)
    "brass": {
        "light": hex_rgba("#f0c25c"),
        "mid": hex_rgba("#d29a34"),
        "dark": hex_rgba("#a5761f"),
        "rim": hex_rgba("#ffe08f"),
    },
}


def new_cell():
    return [[TRANSPARENT for _ in range(16)] for _ in range(16)]


def put(cell, x, y, color):
    if 0 <= x < 16 and 0 <= y < 16:
        cell[y][x] = color


def get(cell, x, y):
    if 0 <= x < 16 and 0 <= y < 16:
        return cell[y][x]
    return TRANSPARENT


def draw_badge(cell, palette):
    """A 14x14 round badge centred in the 16x16 cell."""
    for y in range(1, 15):
        for x in range(1, 15):
            dx = x - 7.5
            dy = y - 7.5
            dist = (dx * dx + dy * dy) ** 0.5
            if dist > 7.1:
                continue
            if dist > 6.1:
                put(cell, x, y, OUTLINE)
            elif dy < -3.2 and dist < 5.9:
                put(cell, x, y, palette["light"])
            elif dy > 2.6:
                put(cell, x, y, palette["dark"])
            elif dx + dy < -4.0:
                put(cell, x, y, palette["rim"])
            else:
                put(cell, x, y, palette["mid"])


def draw_thick_line(cell, x0, y0, x1, y1, color, shade=None):
    """Bresenham line with a 2 pixel brush (extending towards +x/+y)."""
    points = []
    dx = abs(x1 - x0)
    dy = -abs(y1 - y0)
    sx = 1 if x0 < x1 else -1
    sy = 1 if y0 < y1 else -1
    err = dx + dy
    x, y = x0, y0
    while True:
        points.append((x, y))
        if x == x1 and y == y1:
            break
        e2 = 2 * err
        if e2 >= dy:
            err += dy
            x += sx
        if e2 <= dx:
            err += dx
            y += sy
    for (px, py) in points:
        for ox, oy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            put(cell, px + ox, py + oy, color)
    if shade is not None:
        for (px, py) in points:
            put(cell, px + 1, py + 1, shade)


def draw_glyph(cell, active_branch):
    """Y-fork glyph: stem plus three branches, the selected one drawn bright."""
    # stem (bottom centre -> switch point)
    draw_thick_line(cell, 7, 11, 7, 7, ACTIVE, ACTIVE_SHADE)
    stems = [(7, 11), (8, 11), (7, 10), (8, 10), (7, 9), (8, 9), (7, 8), (8, 8)]
    branches = {
        "straight": [(7, 7), (7, 5), (7, 3)],
        "left": [(6, 7), (5, 6), (4, 5), (3, 4)],
        "right": [(8, 7), (9, 6), (10, 5), (11, 4)],
    }
    # dim branches first, then the active one on top
    for name in ("left", "straight", "right"):
        if name == active_branch:
            continue
        pts = branches[name]
        for i in range(len(pts) - 1):
            draw_thick_line(cell, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], INACTIVE, INACTIVE_SHADE)
    pts = branches[active_branch]
    for i in range(len(pts) - 1):
        draw_thick_line(cell, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], ACTIVE, ACTIVE_SHADE)
    for (sx, sy) in stems:
        put(cell, sx, sy, ACTIVE)
    # restore the dark seam between the two stem halves
    for sy in range(8, 12):
        put(cell, 8, sy, ACTIVE_SHADE)


def draw_lock_cell():
    cell = new_cell()
    body = hex_rgba("#ffd24a")
    body_dark = hex_rgba("#c9942a")
    # shackle
    for y in range(1, 7):
        for x in range(4, 12):
            if get(cell, x, y) != TRANSPARENT:
                continue
            outer = (x in (4, 11) and 3 <= y <= 7) or (y in (2, 3) and 5 <= x <= 10)
            inner = (x in (6, 9) and 4 <= y <= 7) or (y == 4 and 6 <= x <= 9)
            if outer and not inner:
                put(cell, x, y, body)
    # outline the shackle rim
    for y in range(1, 7):
        for x in range(3, 13):
            if get(cell, x, y) != TRANSPARENT:
                continue
    # body
    for y in range(6, 14):
        for x in range(3, 13):
            if x in (3, 12) or y in (6, 13):
                put(cell, x, y, OUTLINE)
            elif y == 12 or x == 11:
                put(cell, x, y, body_dark)
            else:
                put(cell, x, y, body)
    # key hole
    put(cell, 7, 9, OUTLINE)
    put(cell, 8, 9, OUTLINE)
    put(cell, 7, 10, OUTLINE)
    put(cell, 8, 10, OUTLINE)
    put(cell, 7, 11, OUTLINE)
    put(cell, 8, 11, OUTLINE)
    return cell


def stamp(sheet, cell, col, row, scale=1):
    for y in range(16):
        for x in range(16):
            px = cell[y][x]
            if px[3] == 0:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    sheet[(row * 16 + y) * scale + sy][(col * 16 + x) * scale + sx] = px


def rotate_cell(cell):
    """90 degree clockwise rotation (unused helper kept for symmetry experiments)."""
    out = new_cell()
    for y in range(16):
        for x in range(16):
            out[x][15 - y] = cell[y][x]
    return out


def write_png(path, pixels):
    height = len(pixels)
    width = len(pixels[0])
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for px in row:
            raw.extend(px)
    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def build_atlas():
    sheet = [[TRANSPARENT for _ in range(64)] for _ in range(64)]
    for row, kind in enumerate(("andesite", "brass")):
        palette = PALETTES[kind]
        for col, branch in enumerate(("straight", "left", "right")):
            cell = new_cell()
            draw_badge(cell, palette)
            draw_glyph(cell, branch)
            stamp(sheet, cell, col, row)
    lock = draw_lock_cell()
    stamp(sheet, lock, 3, 0)
    return sheet


def build_logo():
    """128x128 logo: brass switch icon (right route) on a dark rounded square."""
    cell = new_cell()
    draw_badge(cell, PALETTES["brass"])
    draw_glyph(cell, "right")
    size = 128
    sheet = [[hex_rgba("#232a2f") for _ in range(size)] for _ in range(size)]
    # rounded corners
    radius = 18
    for y in range(size):
        for x in range(size):
            cx = min(max(x, radius), size - 1 - radius)
            cy = min(max(y, radius), size - 1 - radius)
            if (x - cx) ** 2 + (y - cy) ** 2 > radius * radius:
                sheet[y][x] = TRANSPARENT
            elif x < 3 or y < 3 or x >= size - 3 or y >= size - 3:
                sheet[y][x] = hex_rgba("#3e4a52")
    scale = 6
    offset = (size - 16 * scale) // 2
    for y in range(16):
        for x in range(16):
            px = cell[y][x]
            if px[3] == 0:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    sheet[offset + y * scale + sy][offset + x * scale + sx] = px
    return sheet


def build_preview(atlas):
    scale = 8
    w = 64 * scale
    pad = 16
    bg = hex_rgba("#3b4348")
    sheet = [[bg for _ in range(w + pad * 2)] for _ in range(w + pad * 2)]
    for y in range(64):
        for x in range(64):
            px = atlas[y][x]
            if px[3] == 0:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    sheet[pad + y * scale + sy][pad + x * scale + sx] = px
    return sheet


def main():
    atlas = build_atlas()
    write_png(ATLAS_PATH, atlas)
    write_png(LOGO_PATH, build_logo())
    if "--preview" in sys.argv:
        preview = os.path.join(ROOT, "build", "icon_preview.png")
        write_png(preview, build_preview(atlas))
        print("wrote", preview)
    print("wrote", ATLAS_PATH)
    print("wrote", LOGO_PATH)


if __name__ == "__main__":
    main()
