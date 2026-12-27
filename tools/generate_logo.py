#!/usr/bin/env python3
"""Generates the RailSwitch Map mod logo (src/main/resources/icon.png).

Requires Pillow (``pip install pillow``).

The icon borrows the visual language of Create's own mod icon: a round badge
with a white rim, a blueprint-blue grid background and a chunky isometric
illustration with a thick white sticker outline. The illustration itself is a
railway track switch (Create: Steam 'n' Rails) with a Xaero-style red
waypoint pin planted on its straight route.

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
    return int(round(v * SS))


def hex_rgb(value):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16))


def rgba(value, alpha=255):
    r, g, b = hex_rgb(value)
    return (r, g, b, alpha)


# ---------------------------------------------------------------------------
# Blueprint background (Create style)
# ---------------------------------------------------------------------------

BG_CENTER = (128.0, 118.0)
RING_OUTER = 126.0
RING_INNER = 115.5


def blueprint_background():
    """Returns the finished badge background (RGBA, SxS) with the ring and grid."""
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    pixels = img.load()
    for y in range(S):
        py = (y + 0.5) / SS
        dy = py - 128.0
        for x in range(S):
            px = (x + 0.5) / SS
            dx = px - 128.0
            dist = math.hypot(dx, dy)
            if dist > RING_OUTER:
                continue
            if dist > RING_INNER:
                # white rim with a very soft outer edge
                alpha = 255 if dist <= RING_OUTER - 0.6 else int(255 * max(0.0, (RING_OUTER - dist) / 0.6))
                pixels[x, y] = (255, 255, 255, alpha)
                continue

            # base blue: brighter toward the upper centre, darker at the rim
            gx = (px - BG_CENTER[0]) / 118.0
            gy = (py - BG_CENTER[1]) / 118.0
            glow = max(0.0, 1.0 - math.sqrt(gx * gx + gy * gy)) ** 0.9
            r = 56 + 58 * glow
            g = 112 + 66 * glow
            b = 162 + 60 * glow

            # grid lines at multiples of 64, ~14 px wide with soft edges
            lx = px % 64.0
            ly = py % 64.0
            dx_line = min(lx, 64.0 - lx)
            dy_line = min(ly, 64.0 - ly)
            line = 0.0
            if dx_line < 7.2:
                line = max(line, 1.0 - dx_line / 7.2)
            if dy_line < 7.2:
                line = max(line, 1.0 - dy_line / 7.2)
            if line > 0:
                k = 0.24 * min(1.0, line)
                r += (255 - r) * k
                g += (255 - g) * k
                b += (255 - b) * k

            # gentle rim shading so the badge looks slightly domed
            rim = max(0.0, (dist - RING_INNER + 18.0) / 18.0)
            if rim > 0:
                fade = 1.0 - 0.16 * rim
                r *= fade
                g *= fade
                b *= fade
            pixels[x, y] = (int(min(255, r)), int(min(255, g)), int(min(255, b)), 255)
    return img


# ---------------------------------------------------------------------------
# Isometric track switch
# ---------------------------------------------------------------------------

AX, AY = 58.0, 34.0          # isometric ground-plane scale
ORIGIN = (128.0, 152.0)      # ground position of the switch junction

SLEEPER_TOP = "#f2a45f"
SLEEPER_TOP_ALT = "#e6985a"
SLEEPER_SIDE_A = "#c8634a"
SLEEPER_SIDE_B = "#9f4548"

RAIL_TOP = "#f6f9fb"
RAIL_SIDE_A = "#bccad3"
RAIL_SIDE_B = "#8ea2af"


def project(uu, vv, z=0.0):
    return (
        ORIGIN[0] + (uu - vv) * AX,
        ORIGIN[1] + (uu + vv) * AY - z,
    )


def prism(draw, center, dir_vec, along_half, perp_half, z_top, height, top_color, side_a, side_b):
    """Draws an extruded rectangle lying on the ground plane.

    center / dir_vec are top-view (u, v) coordinates; along_half and perp_half
    are half sizes along and across dir_vec.
    """
    cu, cv = center
    du, dv = dir_vec
    length = math.hypot(du, dv)
    du, dv = du / length, dv / length
    pu, pv = -dv, du
    corners = []
    for a, b in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
        corners.append((cu + du * a * along_half + pu * b * perp_half,
                        cv + dv * a * along_half + pv * b * perp_half))
    top = [tuple(u(c) for c in project(pu_, pv_, z_top)) for pu_, pv_ in corners]
    bottom = [(x, y + u(height)) for x, y in top]

    # bottom + every side face, then the top face on top of them
    draw.polygon(bottom, fill=side_b)
    n = len(top)
    for i in range(n):
        j = (i + 1) % n
        dx = top[j][0] - top[i][0]
        draw.polygon([top[i], top[j], bottom[j], bottom[i]],
                     fill=side_a if dx >= 0 else side_b)
    draw.polygon(top, fill=top_color)


def draw_rail_box(draw, start, end, half, z_bottom, z_top):
    """Extruded rail segment between two top-view points, `half` wide on each side."""
    su, sv = start
    eu, ev = end
    du, dv = eu - su, ev - sv
    length = math.hypot(du, dv)
    du, dv = du / length, dv / length
    pu, pv = -dv, du
    corners = [
        (su + pu * half, sv + pv * half),
        (eu + pu * half, ev + pv * half),
        (eu - pu * half, ev - pv * half),
        (su - pu * half, sv - pv * half),
    ]
    top = [tuple(u(c) for c in project(pu_, pv_, z_top)) for pu_, pv_ in corners]
    bottom = [tuple(u(c) for c in project(pu_, pv_, z_bottom)) for pu_, pv_ in corners]
    draw.polygon(bottom, fill=rgba(RAIL_SIDE_B))
    for i in range(4):
        j = (i + 1) % 4
        dx = top[j][0] - top[i][0]
        dy = top[j][1] - top[i][1]
        if dx == 0 and dy == 0:
            continue
        draw.polygon([top[i], top[j], bottom[j], bottom[i]],
                     fill=rgba(RAIL_SIDE_A if dx >= 0 else RAIL_SIDE_B))
    draw.polygon(top, fill=rgba(RAIL_TOP))


def main_line_sleepers(draw):
    # main line along (u, v) = (q, q); the front end is the large q end
    back, front = -0.98, 0.60
    count = 9
    for i in range(count):
        q = front + (back - front) * (i / (count - 1))
        prism(draw, (q, q), (1, 1), 0.052, 0.315, 7.0, 8.0,
              rgba(SLEEPER_TOP_ALT if i % 2 else SLEEPER_TOP),
              rgba(SLEEPER_SIDE_A), rgba(SLEEPER_SIDE_B))


def branch(draw, direction, length, sleepers):
    """Side branch from the junction along `direction` (top-view vector)."""
    du, dv = direction
    n = math.hypot(du, dv)
    du, dv = du / n, dv / n
    pu, pv = -dv, du
    # sleepers from far to near so nearer ones overlap correctly
    for i in range(sleepers - 1, -1, -1):
        t = 0.16 + (length - 0.16) * (i / max(1, sleepers - 1))
        prism(draw, (du * t, dv * t), (du, dv), 0.050, 0.315, 7.0, 8.0,
              rgba(SLEEPER_TOP_ALT if i % 2 else SLEEPER_TOP),
              rgba(SLEEPER_SIDE_A), rgba(SLEEPER_SIDE_B))
    # two rails, drawn from the junction outward
    for lateral in (-0.195, 0.195):
        start = (pu * lateral, pv * lateral)
        end = (du * (length + 0.02) + pu * lateral, dv * (length + 0.02) + pv * lateral)
        draw_rail_box(draw, start, end, 0.050, 7.0, 12.5)


def draw_track(draw):
    # side branches first (they sit "behind" the main line)
    branch(draw, (-1.0, -0.2), 0.86, 6)
    branch(draw, (-0.2, -1.0), 0.86, 6)
    # main line: sleepers then rails
    main_line_sleepers(draw)
    for lateral in (-0.205, 0.205):
        start = (-0.96 + lateral, -0.96 - lateral)
        end = (0.575 + lateral, 0.575 - lateral)
        draw_rail_box(draw, start, end, 0.052, 7.0, 12.5)


# ---------------------------------------------------------------------------
# Xaero-style waypoint pin
# ---------------------------------------------------------------------------

def draw_pin(layer):
    draw = ImageDraw.Draw(layer)
    cx, cy, r = 128.0, 77.0, 22.5
    tip_y = 110.0

    def pin_polygon(grow=0.0):
        pts = []
        for i in range(72):
            a = math.radians(i * 5)
            pts.append((cx + math.cos(a) * (r + grow), cy + math.sin(a) * (r + grow)))
        pts.append((cx, tip_y + grow))
        return pts

    # darker back rim (gives the pin a little thickness)
    rim = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    ImageDraw.Draw(rim).polygon(
        [(u(x + 1.5), u(y + 3.5)) for x, y in pin_polygon()], fill=rgba("#8e2620"))
    layer.alpha_composite(rim)

    # main body with vertical red gradient, masked by the teardrop shape
    body_mask = Image.new("L", layer.size, 0)
    ImageDraw.Draw(body_mask).polygon([(u(x), u(y)) for x, y in pin_polygon()], fill=255)
    grad = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    gp = grad.load()
    top_y, bottom_y = cy - r, tip_y
    for y in range(S):
        t = min(1.0, max(0.0, (y / SS - top_y) / (bottom_y - top_y)))
        if t < 0.45:
            k = t / 0.45
            col = (int(255 + (238 - 255) * k), int(116 + (72 - 116) * k), int(92 + (58 - 92) * k))
        else:
            k = (t - 0.45) / 0.55
            col = (int(238 + (178 - 238) * k), int(72 + (48 - 72) * k), int(58 + (42 - 58) * k))
        row = (col[0], col[1], col[2], 255)
        for x in range(S):
            gp[x, y] = row
    grad.putalpha(body_mask)
    layer.alpha_composite(grad)

    # top-left gloss, clipped to the pin
    gloss = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gloss)
    gd.ellipse([u(cx - r * 0.74), u(cy - r * 0.80), u(cx + r * 0.10), u(cy - r * 0.04)],
               fill=rgba("#ffb59e", 150))
    gloss.putalpha(Image.composite(gloss.getchannel("A"), Image.new("L", (S, S), 0), body_mask))
    gloss = gloss.filter(ImageFilter.GaussianBlur(u(1.6)))
    layer.alpha_composite(gloss)

    # white centre disc
    draw.ellipse([u(cx - 10.2), u(cy - 10.2), u(cx + 10.2), u(cy + 10.2)], fill=rgba("#fff8ee"))

    # little brass cog inside the disc (Create nod)
    teeth = 8
    for i in range(teeth):
        a = i * (2 * math.pi / teeth)
        tx = cx + math.cos(a) * 6.6
        ty = cy + math.sin(a) * 6.6
        draw.ellipse([u(tx - 2.4), u(ty - 2.4), u(tx + 2.4), u(ty + 2.4)], fill=rgba("#a06f1f"))
    draw.ellipse([u(cx - 6.0), u(cy - 6.0), u(cx + 6.0), u(cy + 6.0)], fill=rgba("#dba637"))
    draw.ellipse([u(cx - 5.2), u(cy - 5.7), u(cx + 4.1), u(cy + 3.8)], fill=rgba("#f4c862"))
    draw.ellipse([u(cx - 2.3), u(cy - 2.3), u(cx + 2.3), u(cy + 2.3)], fill=rgba("#7c5414"))


# ---------------------------------------------------------------------------
# Assembly
# ---------------------------------------------------------------------------

def build_icon():
    bg = blueprint_background()

    # Illustration on its own transparent layer so we can compute the sticker outline.
    art = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    draw_track(ImageDraw.Draw(art))
    draw_pin(art)

    alpha = art.getchannel("A")

    # Soft shadow under the sticker.
    shadow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    sh_mask = alpha.filter(ImageFilter.GaussianBlur(u(3.2)))
    shifted = Image.new("L", (S, S), 0)
    shifted.paste(sh_mask, (0, u(4.5)))
    shadow.putalpha(Image.eval(shifted, lambda v: int(v * 0.35)))
    bg.alpha_composite(shadow)

    # White sticker border: dilate the silhouette with a blurred threshold.
    border = alpha.filter(ImageFilter.GaussianBlur(u(3.3))).point(lambda v: 255 if v > 22 else 0)
    border = border.filter(ImageFilter.GaussianBlur(u(0.45)))
    white = Image.new("RGBA", (S, S), (255, 255, 255, 0))
    white.putalpha(border)
    bg.alpha_composite(white)

    bg.alpha_composite(art)
    return bg.resize((OUT, OUT), Image.LANCZOS)


def build_preview(icon):
    sizes = (256, 128, 64, 32)
    pad = 24
    gap = 24
    width = pad * 2 + sum(sizes) + gap * (len(sizes) - 1)
    height = pad * 2 + 256
    preview = Image.new("RGBA", (width, height * 2), (0, 0, 0, 255))
    preview.paste(Image.new("RGBA", (width, height), (34, 40, 46, 255)), (0, 0))
    preview.paste(Image.new("RGBA", (width, height), (228, 231, 235, 255)), (0, height))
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
