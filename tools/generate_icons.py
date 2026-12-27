#!/usr/bin/env python3
"""Generates the RailSwitch Map icon assets.

Outputs (relative to the project root):
  src/main/resources/assets/railswitchmap/textures/gui/switch_icons.png   512x512 atlas
  src/main/resources/icon.png                                            128x128 mod logo
Pass --preview to additionally write build/icon_preview.png (2x upscaled atlas).

The atlas is a 512x512 sheet of 32x32 cells (pure standard library, no Pillow):

  column 0 : 3-way switch (straight + left + right), straight route active
  column 1 : 3-way switch, left route active
  column 2 : 3-way switch, right route active
  column 3 : left + straight switch, straight route active
  column 4 : left + straight switch, left route active
  column 5 : right + straight switch, straight route active
  column 6 : right + straight switch, right route active
  column 7 : left + right switch, left route active
  column 8 : left + right switch, right route active
  column 9 : padlock overlay shown on switches locked by redstone
  row 0    : andesite (manual) switch badge
  row 1    : brass (automatic) switch badge
  row 2    : andesite badge, greyed out (redstone locked)
  row 3    : brass badge, greyed out (redstone locked)

The four switch shapes mirror the in-game track switch overlay (3-way, left/right,
left/straight, right/straight); the active route is drawn bright and the unused
branches are drawn dimmed, just like the official HUD icons.
"""

import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ATLAS_PATH = os.path.join(RES, "assets", "railswitchmap", "textures", "gui", "switch_icons.png")
LOGO_PATH = os.path.join(RES, "icon.png")

CELL = 32
SHEET = 512  # 16 cells of 32 px per row (only the first 10 columns are used)

TRANSPARENT = (0, 0, 0, 0)


def hex_rgba(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


OUTLINE = hex_rgba("#1b1f22")
ACTIVE = hex_rgba("#ffffff")
INACTIVE = hex_rgba("#a9b3b9")
GLYPH_HALO = hex_rgba("#1c2226")

PALETTES = {
    # row 0: andesite (stone grey)
    "andesite": {
        "light": hex_rgba("#a9b2b8"),
        "mid": hex_rgba("#858e94"),
        "dark": hex_rgba("#626a70"),
        "rim": hex_rgba("#c6cdd1"),
    },
    # row 1: brass (warm gold)
    "brass": {
        "light": hex_rgba("#efc25b"),
        "mid": hex_rgba("#d09a34"),
        "dark": hex_rgba("#a1721e"),
        "rim": hex_rgba("#ffe08f"),
    },
}

# Glyph definitions: which branches exist, and which one is highlighted.
GLYPHS = [
    ("SLR", "S"),  # 0: 3-way, straight
    ("SLR", "L"),  # 1: 3-way, left
    ("SLR", "R"),  # 2: 3-way, right
    ("LS", "S"),   # 3: left + straight, straight
    ("LS", "L"),   # 4: left + straight, left
    ("RS", "S"),   # 5: right + straight, straight
    ("RS", "R"),   # 6: right + straight, right
    ("LR", "L"),   # 7: left + right, left
    ("LR", "R"),   # 8: left + right, right
]
LOCK_COLUMN = 9


def new_cell():
    return [[TRANSPARENT for _ in range(CELL)] for _ in range(CELL)]


def put(cell, x, y, color):
    if 0 <= x < CELL and 0 <= y < CELL:
        cell[y][x] = color


def draw_badge(cell, palette):
    """Round badge centred in the cell with a dark outline."""
    center = (CELL - 1) / 2.0
    for y in range(CELL):
        for x in range(CELL):
            dx = x - center
            dy = y - center
            dist = (dx * dx + dy * dy) ** 0.5
            if dist > 14.4:
                continue
            if dist > 12.6:
                put(cell, x, y, OUTLINE)
            elif dy < -6.4 and dist < 12.2:
                put(cell, x, y, palette["light"])
            elif dy > 5.2:
                put(cell, x, y, palette["dark"])
            elif dx + dy < -8.0:
                put(cell, x, y, palette["rim"])
            else:
                put(cell, x, y, palette["mid"])


def dist_to_segment(px, py, x0, y0, x1, y1):
    vx = x1 - x0
    vy = y1 - y0
    length_sq = vx * vx + vy * vy
    if length_sq == 0:
        return ((px - x0) ** 2 + (py - y0) ** 2) ** 0.5
    t = ((px - x0) * vx + (py - y0) * vy) / length_sq
    t = max(0.0, min(1.0, t))
    cx = x0 + t * vx
    cy = y0 + t * vy
    return ((px - cx) ** 2 + (py - cy) ** 2) ** 0.5


def draw_stroke(cell, x0, y0, x1, y1, core, edge, halo=None, radius=1.3, halo_radius=2.35):
    """Thick line, optionally with a dark halo drawn behind the coloured core."""
    min_x = max(0, int(min(x0, x1) - halo_radius - 2))
    max_x = min(CELL - 1, int(max(x0, x1) + halo_radius + 2))
    min_y = max(0, int(min(y0, y1) - halo_radius - 2))
    max_y = min(CELL - 1, int(max(y0, y1) + halo_radius + 2))
    pixels = []
    for y in range(min_y, max_y + 1):
        for x in range(min_x, max_x + 1):
            d = dist_to_segment(x + 0.5, y + 0.5, x0, y0, x1, y1)
            if d <= halo_radius:
                pixels.append((x, y, d))
    if halo is not None:
        for x, y, d in pixels:
            if d > radius:
                put(cell, x, y, halo)
    for x, y, d in pixels:
        if d <= radius:
            put(cell, x, y, core if d <= radius - 0.75 else edge)


# Geometry (cell-local): stem from the bottom edge up to the junction.
JUNCTION = (15.5, 19.0)
STEM_BOTTOM = (15.5, 26.0)
BRANCH_ENDS = {
    "S": (15.5, 6.5),
    "L": (8.5, 8.5),
    "R": (22.5, 8.5),
}
BRUSH_RADIUS = 1.5


def raster_glyph(branches, active):
    """Rasterises the glyph into a mask: 0 = empty, 1 = inactive branch, 2 = active route."""
    mask = [[0 for _ in range(CELL)] for _ in range(CELL)]

    def stroke(x0, y0, x1, y1, value):
        min_x = max(0, int(min(x0, x1) - BRUSH_RADIUS - 1))
        max_x = min(CELL - 1, int(max(x0, x1) + BRUSH_RADIUS + 1))
        min_y = max(0, int(min(y0, y1) - BRUSH_RADIUS - 1))
        max_y = min(CELL - 1, int(max(y0, y1) + BRUSH_RADIUS + 1))
        for y in range(min_y, max_y + 1):
            for x in range(min_x, max_x + 1):
                if dist_to_segment(x + 0.5, y + 0.5, x0, y0, x1, y1) <= BRUSH_RADIUS:
                    mask[y][x] = value

    # stem is always the active colour
    stroke(STEM_BOTTOM[0], STEM_BOTTOM[1], JUNCTION[0], JUNCTION[1], 2)
    # dimmed branches first, the active branch afterwards so it wins at the junction
    for branch in ("L", "S", "R"):
        if branch == active or branch not in branches:
            continue
        end = BRANCH_ENDS[branch]
        stroke(JUNCTION[0], JUNCTION[1], end[0], end[1], 1)
    end = BRANCH_ENDS[active]
    stroke(JUNCTION[0], JUNCTION[1], end[0], end[1], 2)
    return mask


def draw_glyph(cell, branches, active):
    mask = raster_glyph(branches, active)
    # 1 px dark halo around the whole glyph silhouette for contrast on both badges
    for y in range(CELL):
        for x in range(CELL):
            if mask[y][x] != 0:
                continue
            touching = False
            for oy in (-1, 0, 1):
                for ox in (-1, 0, 1):
                    ny, nx = y + oy, x + ox
                    if 0 <= ny < CELL and 0 <= nx < CELL and mask[ny][nx] != 0:
                        touching = True
            if touching:
                put(cell, x, y, GLYPH_HALO)
    # glyph colours
    for y in range(CELL):
        for x in range(CELL):
            value = mask[y][x]
            if value == 2:
                put(cell, x, y, ACTIVE)
            elif value == 1:
                put(cell, x, y, INACTIVE)


def draw_lock_cell():
    cell = new_cell()
    body = hex_rgba("#ffd24a")
    body_dark = hex_rgba("#c9942a")
    # shackle: an arch drawn as two thick legs plus a top bar
    draw_stroke(cell, 10.5, 13.5, 10.5, 8.0, body, body_dark, radius=1.8)
    draw_stroke(cell, 21.5, 13.5, 21.5, 8.0, body, body_dark, radius=1.8)
    draw_stroke(cell, 10.5, 8.0, 21.5, 8.0, body, body_dark, radius=1.8)
    # body
    for y in range(13, 28):
        for x in range(6, 26):
            if x in (6, 25) or y in (13, 27):
                put(cell, x, y, OUTLINE)
            elif y >= 25 or x >= 23:
                put(cell, x, y, body_dark)
            elif x == 9 and y == 15:
                put(cell, x, y, hex_rgba("#fff0b0"))
            else:
                put(cell, x, y, body)
    # key hole
    for y in range(18, 21):
        for x in range(14, 18):
            put(cell, x, y, OUTLINE)
    for y in range(21, 25):
        for x in range(15, 17):
            put(cell, x, y, OUTLINE)
    return cell


def stamp(sheet, cell, col, row, scale=1):
    for y in range(CELL):
        for x in range(CELL):
            px = cell[y][x]
            if px[3] == 0:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    sheet[(row * CELL + y) * scale + sy][(col * CELL + x) * scale + sx] = px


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


def glyph_cell(badge, branches, active):
    cell = new_cell()
    draw_badge(cell, PALETTES[badge])
    draw_glyph(cell, branches, active)
    return cell


def greyed(cell, factor=0.74):
    """Desaturates and dims a cell for the redstone-locked state."""
    out = new_cell()
    for y in range(CELL):
        for x in range(CELL):
            r, g, b, a = cell[y][x]
            if a == 0:
                continue
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            # keep a hint of the original hue so the active route still stands out
            r2 = int(round((lum * 0.88 + r * 0.12) * factor))
            g2 = int(round((lum * 0.88 + g * 0.12) * factor))
            b2 = int(round((lum * 0.88 + b * 0.12) * factor))
            out[y][x] = (min(255, r2), min(255, g2), min(255, b2), a)
    return out


def build_atlas():
    sheet = [[TRANSPARENT for _ in range(SHEET)] for _ in range(SHEET)]
    rows = ("andesite", "brass", "andesite_locked", "brass_locked")
    for row, kind in enumerate(rows):
        locked = kind.endswith("_locked")
        badge = kind[:-len("_locked")] if locked else kind
        for col, (branches, active) in enumerate(GLYPHS):
            cell = glyph_cell(badge, branches, active)
            if locked:
                cell = greyed(cell)
            stamp(sheet, cell, col, row)
    stamp(sheet, draw_lock_cell(), LOCK_COLUMN, 0)
    return sheet


def build_logo():
    """128x128 logo: brass 3-way switch (straight active) on a dark rounded square."""
    cell = glyph_cell("brass", "SLR", "S")
    size = 128
    sheet = [[hex_rgba("#232a2f") for _ in range(size)] for _ in range(size)]
    radius = 18
    for y in range(size):
        for x in range(size):
            cx = min(max(x, radius), size - 1 - radius)
            cy = min(max(y, radius), size - 1 - radius)
            if (x - cx) ** 2 + (y - cy) ** 2 > radius * radius:
                sheet[y][x] = TRANSPARENT
            elif x < 3 or y < 3 or x >= size - 3 or y >= size - 3:
                sheet[y][x] = hex_rgba("#3e4a52")
    scale = 3
    offset = (size - CELL * scale) // 2
    for y in range(CELL):
        for x in range(CELL):
            px = cell[y][x]
            if px[3] == 0:
                continue
            for sy in range(scale):
                for sx in range(scale):
                    sheet[offset + y * scale + sy][offset + x * scale + sx] = px
    return sheet


def build_preview(atlas):
    """2x upscaled view of the used cells (10 columns x 4 rows)."""
    scale = 2
    cols, rows = 10, 4
    pad = 16
    w = cols * CELL * scale + pad * 2
    h = rows * CELL * scale + pad * 2
    bg = hex_rgba("#39424a")
    sheet = [[bg for _ in range(w)] for _ in range(h)]
    for row in range(rows):
        for col in range(cols):
            for y in range(CELL):
                for x in range(CELL):
                    px = atlas[row * CELL + y][col * CELL + x]
                    if px[3] == 0:
                        continue
                    for sy in range(scale):
                        for sx in range(scale):
                            sheet[pad + (row * CELL + y) * scale + sy][pad + (col * CELL + x) * scale + sx] = px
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
