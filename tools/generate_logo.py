#!/usr/bin/env python3
"""Generates the RailSwitch Map mod logo (src/main/resources/icon.png).

Requires Pillow (``pip install pillow``).

The icon combines the three mods this project builds on:

* Create — the andesite casing plate with brass rivets and the big brass cogwheel base
* Create: Steam 'n' Rails — the white route / dimmed branches of a track switch
* Xaero's World Map — a map tile with terrain and grid, marked with a red waypoint pin

Everything is drawn at 4x and downsampled with Lanczos for clean edges.

Usage:
  python tools/generate_logo.py             # writes src/main/resources/icon.png (256x256)
  python tools/generate_logo.py --preview   # additionally writes build/logo_preview.png
"""

import math
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ICON_PATH = os.path.join(RES, "icon.png")
PREVIEW_PATH = os.path.join(ROOT, "build", "logo_preview.png")

OUT = 256          # final icon size in pixels
SS = 4             # supersampling factor
S = OUT * SS       # working resolution (1024)


def u(v):
    """Design units (0..256) -> working pixels (rounded to whole pixels)."""
    return int(round(v * SS))


def rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


def rgba(value, alpha):
    r, g, b, _ = rgb(value)
    return (r, g, b, alpha)


def new_mask():
    return Image.new("L", (S, S), 0)


def mask_from_draw(draw_fn):
    mask = new_mask()
    draw_fn(ImageDraw.Draw(mask))
    return mask


def compose_mask(img, mask, color, blur=0.0):
    """Fills a mask with a flat colour or gradient and composites it onto an RGBA image."""
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    if isinstance(color, Image.Image):
        layer = color.convert("RGBA").copy()
        layer.putalpha(mask)
    else:
        layer.paste(Image.new("RGBA", img.size, color), (0, 0), mask)
    if blur > 0:
        layer = layer.filter(ImageFilter.GaussianBlur(blur))
    img.alpha_composite(layer)


def shadow(img, mask, offset=(0, 0), blur=0.0, color=(0, 0, 0, 110)):
    layer = Image.new("RGBA", img.size, color)
    layer.putalpha(Image.eval(mask, lambda v: int(v * color[3] / 255)))
    if blur > 0:
        layer = layer.filter(ImageFilter.GaussianBlur(blur))
    if offset != (0, 0):
        shifted = Image.new("RGBA", img.size, (0, 0, 0, 0))
        shifted.alpha_composite(layer, dest=offset)
        layer = shifted
    img.alpha_composite(layer)


def vertical_gradient(stops):
    """stops: list of (position 0..1, '#rrggbb'). Returns an SxS RGB image."""
    column = Image.new("RGB", (1, S))
    px = column.load()
    parsed = [(pos, rgb(col)) for pos, col in stops]
    for y in range(S):
        t = y / (S - 1)
        c0, c1 = parsed[0], parsed[-1]
        for i in range(len(parsed) - 1):
            if parsed[i][0] <= t <= parsed[i + 1][0]:
                c0, c1 = parsed[i], parsed[i + 1]
                break
        span = max(1e-6, c1[0] - c0[0])
        k = min(1.0, max(0.0, (t - c0[0]) / span))
        r = int(c0[1][0] + (c1[1][0] - c0[1][0]) * k)
        g = int(c0[1][1] + (c1[1][1] - c0[1][1]) * k)
        b = int(c0[1][2] + (c1[1][2] - c0[1][2]) * k)
        px[0, y] = (r, g, b)
    return column.resize((S, S), Image.BILINEAR)


def rounded_mask(box, radius):
    return mask_from_draw(lambda d: d.rounded_rectangle(box, radius=radius, fill=255))


def circle_mask(cx, cy, r):
    return mask_from_draw(lambda d: d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255))


def thick_line(draw, p0, p1, width, fill=255):
    draw.line([p0, p1], fill=fill, width=int(round(width)))
    r = width / 2.0
    for px, py in (p0, p1):
        draw.ellipse([px - r, py - r, px + r, py + r], fill=fill)


# ---------------------------------------------------------------------------
# Pieces
# ---------------------------------------------------------------------------

CENTER = (128.0, 128.0)


def cog_geometry():
    """Returns (tooth polygons, root circle radius, tooth outer radius)."""
    teeth = []
    count = 12
    outer_r = 106.0
    root_r = 92.5
    half_tip = 7.2
    half_root = 10.4
    for i in range(count):
        a = -90 + i * (360.0 / count)
        pts = []
        for ang, rad in (
            (a - half_root, root_r - 4),
            (a - half_tip, outer_r - 3),
            (a - (half_tip - 2.2), outer_r),
            (a + (half_tip - 2.2), outer_r),
            (a + half_tip, outer_r - 3),
            (a + half_root, root_r - 4),
        ):
            rad_ang = math.radians(ang)
            pts.append((CENTER[0] + math.cos(rad_ang) * rad, CENTER[1] + math.sin(rad_ang) * rad))
        teeth.append(pts)
    return teeth, root_r, outer_r


def draw_tile(img):
    # Dark slate plate with a subtle vertical gradient.
    tile_mask = rounded_mask([u(3), u(3), u(253), u(253)], u(46))
    shadow(img, tile_mask, offset=(0, u(2)), blur=u(3), color=(0, 0, 0, 150))
    gradient = vertical_gradient([(0.0, "#2a343b"), (0.45, "#1d252b"), (1.0, "#12181c")])
    compose_mask(img, tile_mask, gradient)

    # Andesite-like bevel: light top edge, dark bottom edge, inner hairline.
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([u(3), u(3), u(253), u(253)], radius=u(46), outline=rgba("#4e5b64", 220), width=u(2.2))
    d.rounded_rectangle([u(8.5), u(8.5), u(247.5), u(247.5)], radius=u(41), outline=rgba("#0e1316", 200), width=u(1.6))
    # top-left sheen
    sheen = mask_from_draw(lambda dr: dr.arc([u(12), u(12), u(244), u(244)], start=196, end=300, fill=255, width=u(3)))
    sheen = sheen.filter(ImageFilter.GaussianBlur(u(1.2)))
    compose_mask(img, sheen, rgba("#9fb0bb", 70))

    # Corner rivets (Create casing screws).
    for cx, cy in ((30, 30), (226, 30), (30, 226), (226, 226)):
        d.ellipse([u(cx - 6.2), u(cy - 6.2), u(cx + 6.2), u(cy + 6.2)], fill=rgba("#0c1114", 240))
        d.ellipse([u(cx - 4.6), u(cy - 4.6), u(cx + 4.6), u(cy + 4.6)], fill=rgb("#6f7c84"))
        d.ellipse([u(cx - 4.0), u(cy - 4.0), u(cx + 2.2), u(cy + 2.2)], fill=rgb("#aab6bd"))
        d.ellipse([u(cx - 1.6), u(cy - 2.0), u(cx + 1.6), u(cy + 1.6)], fill=rgba("#2e373d", 230))


def draw_cog(img):
    teeth, root_r, outer_r = cog_geometry()

    def cog_polygons(draw, grow):
        # root disc
        draw.ellipse(
            [u(CENTER[0] - root_r - grow), u(CENTER[1] - root_r - grow),
             u(CENTER[0] + root_r + grow), u(CENTER[1] + root_r + grow)], fill=255)
        # teeth: scale around the centre to "grow" for the outline pass
        for pts in teeth:
            grown = []
            for x, y in pts:
                dx, dy = x - CENTER[0], y - CENTER[1]
                length = math.hypot(dx, dy)
                k = (length + grow) / length
                grown.append((u(CENTER[0] + dx * k), u(CENTER[1] + dy * k)))
            draw.polygon(grown, fill=255)

    body_mask = mask_from_draw(lambda d: cog_polygons(d, 0))
    outline_mask = mask_from_draw(lambda d: cog_polygons(d, 2.6))

    # Drop shadow of the whole cog onto the casing.
    shadow(img, outline_mask, offset=(0, u(4)), blur=u(4.5), color=(0, 0, 0, 170))
    compose_mask(img, outline_mask, rgb("#1b1206"))

    # Brass gradient, light from the top-left.
    brass = vertical_gradient([
        (0.0, "#ffe8a6"),
        (0.30, "#f0c05a"),
        (0.55, "#d59e36"),
        (0.80, "#b17c24"),
        (1.0, "#8c5f17"),
    ])
    compose_mask(img, body_mask, brass)

    # Soft highlight band along the upper-left rim of the teeth/base.
    highlight = mask_from_draw(lambda d: d.ellipse(
        [u(CENTER[0] - 98), u(CENTER[1] - 100), u(CENTER[0] + 70), u(CENTER[1] + 64)], fill=255))
    highlight = Image.composite(highlight, new_mask(), body_mask).filter(ImageFilter.GaussianBlur(u(9)))
    compose_mask(img, Image.eval(highlight, lambda v: int(v * 0.30)), rgb("#fff3c8"))

    # Shaded lower-right falloff.
    shade = mask_from_draw(lambda d: d.ellipse(
        [u(CENTER[0] - 30), u(CENTER[1] - 10), u(CENTER[0] + 115), u(CENTER[1] + 120)], fill=255))
    shade = Image.composite(shade, new_mask(), body_mask).filter(ImageFilter.GaussianBlur(u(11)))
    compose_mask(img, Image.eval(shade, lambda v: int(v * 0.30)), rgb("#3a2405"))

    d = ImageDraw.Draw(img)
    # Machined groove on the brass ring.
    for r, col, width in ((87.0, rgba("#6b4811", 170), 1.6), (84.6, rgba("#ffeab0", 90), 1.1)):
        d.ellipse([u(CENTER[0] - r), u(CENTER[1] - r), u(CENTER[0] + r), u(CENTER[1] + r)], outline=col, width=u(width))

    # Eight hub bolts around the map face.
    for i in range(8):
        ang = math.radians(i * 45 + 22.5)
        bx = CENTER[0] + math.cos(ang) * 78.0
        by = CENTER[1] + math.sin(ang) * 78.0
        d.ellipse([u(bx - 5.2), u(by - 5.2), u(bx + 5.2), u(by + 5.2)], fill=rgba("#3a2608", 235))
        d.ellipse([u(bx - 4.0), u(by - 4.0), u(bx + 4.0), u(by + 4.0)], fill=rgb("#e7b64f"))
        d.ellipse([u(bx - 3.4), u(by - 3.6), u(bx + 1.4), u(by + 1.2)], fill=rgb("#ffe7a3"))
        d.ellipse([u(bx - 1.2), u(by - 1.4), u(bx + 1.2), u(by + 1.2)], fill=rgba("#6b4811", 220))


def draw_map_face(img):
    cx, cy = CENTER
    face_r = 67.0
    # Dark socket around the face.
    d = ImageDraw.Draw(img)
    d.ellipse([u(cx - face_r - 3.5), u(cy - face_r - 3.5), u(cx + face_r + 3.5), u(cy + face_r + 3.5)], fill=rgb("#1a1105"))
    d.ellipse([u(cx - face_r - 1.8), u(cy - face_r - 1.8), u(cx + face_r + 1.8), u(cy + face_r + 1.8)], fill=rgb("#5d3f10"))

    face_mask = circle_mask(u(cx), u(cy), u(face_r))
    ocean = vertical_gradient([(0.0, "#224654"), (0.55, "#1b3541"), (1.0, "#12242d")])
    compose_mask(img, face_mask, ocean)

    # --- Stylised world map terrain (Xaero's world map feel), clipped to the face ---
    terrain = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    td = ImageDraw.Draw(terrain)

    def blob(points, color):
        td.polygon([(u(x), u(y)) for x, y in points], fill=color)

    # Landmass upper-right (forest green with a brighter core).
    blob([(152, 70), (176, 64), (192, 78), (190, 100), (172, 112), (150, 104), (144, 88)], rgba("#3d6b4a", 235))
    blob([(158, 78), (176, 74), (184, 86), (178, 100), (162, 102), (152, 90)], rgba("#588a5a", 235))
    # Landmass lower-left (sand / plains).
    blob([(68, 150), (86, 136), (104, 142), (110, 162), (96, 180), (76, 178), (64, 166)], rgba("#8c7a4c", 230))
    blob([(74, 154), (88, 146), (98, 152), (96, 166), (82, 170), (72, 164)], rgba("#b09a63", 230))
    # Small islands.
    blob([(184, 152), (194, 150), (197, 160), (188, 166), (180, 160)], rgba("#3d6b4a", 220))
    blob([(112, 74), (122, 70), (126, 79), (117, 85), (108, 81)], rgba("#4a7a54", 220))
    # River / canal cutting through the middle-left.
    td.line([(u(60), u(112)), (u(78), u(118)), (u(94), u(112)), (u(108), u(122)), (u(118), u(136))],
            fill=rgba("#2f6a88", 230), width=u(6), joint="curve")
    td.line([(u(60), u(112)), (u(78), u(118)), (u(94), u(112)), (u(108), u(122)), (u(118), u(136))],
            fill=rgba("#4b8cab", 160), width=u(2), joint="curve")

    clipped = Image.composite(terrain, Image.new("RGBA", (S, S), (0, 0, 0, 0)), face_mask)
    img.alpha_composite(clipped)

    # Map grid lines.
    grid = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grid)
    step = 17.0
    for i in range(-4, 5):
        offset = cx + i * step
        gd.line([(u(offset), 0), (u(offset), S)], fill=rgba("#bfe0ea", 46), width=u(1.0))
        offset = cy + i * step
        gd.line([(0, u(offset)), (S, u(offset))], fill=rgba("#bfe0ea", 46), width=u(1.0))
    grid.putalpha(Image.composite(grid.getchannel("A"), new_mask(), face_mask))
    img.alpha_composite(grid)

    # Inner shadow ring and rim highlight on the map face.
    ring = mask_from_draw(lambda dr: dr.ellipse(
        [u(cx - face_r + 2), u(cy - face_r + 2), u(cx + face_r - 2), u(cy + face_r - 2)], outline=255, width=u(4)))
    ring = ring.filter(ImageFilter.GaussianBlur(u(1.8)))
    compose_mask(img, Image.eval(ring, lambda v: int(v * 0.55)), rgb("#05090b"))
    d = ImageDraw.Draw(img)
    d.arc([u(cx - face_r + 1.2), u(cy - face_r + 1.2), u(cx + face_r - 1.2), u(cy + face_r - 1.2)],
          start=18, end=168, fill=rgba("#e9c66f", 130), width=u(1.4))


def draw_switch(img):
    """Steam 'n' Rails track switch: bright active route, dimmed unused branches."""
    junction = (128.0, 148.0)
    stem_end = (128.0, 192.0)
    routes = {
        "L": (96.0, 104.0),
        "S": (128.0, 98.0),
        "R": (160.0, 104.0),
    }
    active = "S"

    def stroke(draw, p0, p1, width, fill):
        thick_line(draw, (u(p0[0]), u(p0[1])), (u(p1[0]), u(p1[1])), u(width), fill)

    # Dark halo for the whole lattice so it reads on light terrain and ocean alike.
    halo = mask_from_draw(lambda d: (
        stroke(d, stem_end, junction, 18.0, 255),
        [stroke(d, junction, routes[k], 18.0, 255) for k in ("L", "R", "S")],
    ))
    halo = halo.filter(ImageFilter.GaussianBlur(u(0.8)))
    compose_mask(img, halo, rgba("#060b0e", 235))

    # Dimmed unused branches first.
    for key in ("L", "R"):
        if key == active:
            continue
        branch = mask_from_draw(lambda d, k=key: stroke(d, junction, routes[k], 10.5, 255))
        compose_mask(img, branch, rgb("#6f8492"))
        inner = mask_from_draw(lambda d, k=key: stroke(d, junction, routes[k], 6.0, 255))
        compose_mask(img, inner, rgb("#a2b4be"))

    # Active route: stem + straight branch, bright white with a warm highlight.
    active_mask = mask_from_draw(lambda d: (
        stroke(d, stem_end, junction, 11.5, 255),
        stroke(d, junction, routes[active], 11.5, 255),
    ))
    compose_mask(img, active_mask, rgb("#ffffff"))
    warm = mask_from_draw(lambda d: (
        stroke(d, stem_end, junction, 4.2, 255),
        stroke(d, junction, routes[active], 4.2, 255),
    ))
    compose_mask(img, warm, rgba("#ffe9bd", 220))

    # Soft glow behind the active route.
    glow = active_mask.filter(ImageFilter.GaussianBlur(u(3.2)))
    glow_layer = Image.new("RGBA", img.size, (255, 244, 214, 0))
    glow_layer.putalpha(Image.eval(glow, lambda v: int(v * 0.22)))
    img.alpha_composite(glow_layer)


def draw_pin(img):
    """Xaero-style red waypoint pin planted at the end of the active route."""
    cx, cy, r = 128.0, 69.0, 16.0
    tip = (128.0, 96.0)

    def pin_shapes(draw, grow, fill=255):
        # bulb
        draw.ellipse([u(cx - r - grow), u(cy - r - grow), u(cx + r + grow), u(cy + r + grow)], fill=fill)
        # tail triangle, widened for the outline pass
        dx = 11.0 + grow * 0.55
        base_y = 80.0
        tip_y = tip[1] + grow
        draw.polygon([(u(cx - dx), u(base_y)), (u(cx + dx), u(base_y)), (u(cx), u(tip_y))], fill=fill)
        # round the tip a little
        draw.ellipse([u(cx - 3.2 - grow * 0.4), u(tip_y - 3.2), u(cx + 3.2 + grow * 0.4), u(tip_y + 3.2)], fill=fill)

    body = mask_from_draw(lambda d: pin_shapes(d, 0))
    outer = mask_from_draw(lambda d: pin_shapes(d, 2.6))

    # Shadow on the map.
    drop = mask_from_draw(lambda d: pin_shapes(d, 2.6))
    shadow_layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    shifted = Image.new("L", img.size, 0)
    shifted.paste(drop, (0, u(3)))
    shadow_layer.putalpha(Image.eval(shifted, lambda v: int(v * 0.55)))
    shadow_layer = shadow_layer.filter(ImageFilter.GaussianBlur(u(2.0)))
    img.alpha_composite(shadow_layer)

    # White outer rim then red body.
    compose_mask(img, outer, rgb("#f7f1e4"))
    red_grad = vertical_gradient([(0.0, "#ff7058"), (0.45, "#e44d3c"), (1.0, "#b52f24")])
    compose_mask(img, body, red_grad)

    # Glossy highlight on the upper-left of the bulb.
    gloss = circle_mask(u(cx), u(cy), u(r * 0.82))
    gloss_layer = Image.new("RGBA", img.size, (255, 255, 255, 0))
    gloss_layer.putalpha(Image.eval(gloss, lambda v: int(v * 0.20)))
    clip = circle_mask(u(cx - 4.5), u(cy - 5.0), u(r * 0.52))
    gloss_layer.putalpha(Image.composite(gloss_layer.getchannel("A"), new_mask(), clip))
    img.alpha_composite(gloss_layer)

    d = ImageDraw.Draw(img)
    # White waypoint dot.
    d.ellipse([u(cx - 6.4), u(cy - 6.4), u(cx + 6.4), u(cy + 6.4)], fill=rgb("#fffaf0"))
    # Tiny brass gear in the middle of the pin: the switch to be thrown.
    gear = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gear)
    for i in range(8):
        ang = math.radians(i * 45)
        gx = cx + math.cos(ang) * 4.6
        gy = cy + math.sin(ang) * 4.6
        gd.ellipse([u(gx - 1.55), u(gy - 1.55), u(gx + 1.55), u(gy + 1.55)], fill=rgb("#c8912c"))
    gd.ellipse([u(cx - 3.7), u(cy - 3.7), u(cx + 3.7), u(cy + 3.7)], fill=rgb("#e0aa3e"))
    gd.ellipse([u(cx - 1.5), u(cy - 1.5), u(cx + 1.5), u(cy + 1.5)], fill=rgb("#7a5514"))
    img.alpha_composite(gear)


def build_icon():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw_tile(img)
    draw_cog(img)
    draw_map_face(img)
    draw_switch(img)
    draw_pin(img)
    return img.resize((OUT, OUT), Image.LANCZOS)


def build_preview(icon):
    """Shows the icon at 256 / 128 / 64 px on dark and light backgrounds."""
    sizes = (256, 128, 64, 32)
    pad = 24
    gap = 24
    width = pad * 2 + sum(sizes) + gap * (len(sizes) - 1)
    height = pad * 2 + 256
    preview = Image.new("RGBA", (width, height * 2), (0, 0, 0, 255))
    dark = Image.new("RGBA", (width, height), (34, 40, 46, 255))
    light = Image.new("RGBA", (width, height), (228, 231, 235, 255))
    preview.paste(dark, (0, 0))
    preview.paste(light, (0, height))
    for row, bg in enumerate((preview, preview)):
        pass
    for y0 in (0, height):
        x = pad
        for size in sizes:
            scaled = icon.resize((size, size), Image.LANCZOS)
            preview.alpha_composite(scaled, (x, y0 + pad))
            x += size + gap
    return preview


def main():
    icon = build_icon()
    os.makedirs(os.path.dirname(ICON_PATH), exist_ok=True)
    icon.save(ICON_PATH)
    print("wrote", ICON_PATH)
    if "--preview" in sys.argv:
        os.makedirs(os.path.dirname(PREVIEW_PATH), exist_ok=True)
        build_preview(icon).save(PREVIEW_PATH)
        print("wrote", PREVIEW_PATH)


if __name__ == "__main__":
    main()
