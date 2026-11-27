#!/usr/bin/env python3
"""Launcher-icon concepts for Απολυτίκια (phase 1 drafts).

Each concept is at most 5 simple shapes on the 108×108 adaptive-icon canvas, all inside a
radius-31 circle around the centre (the 66 safe zone's corners would be cut by round masks).
The same geometry is written as SVG (foreground + background) and rendered to PNG.

    python3 -I icon_drafts/make_icons.py
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
CANVAS = 108
SAFE_RADIUS = 31  # every point of every shape must lie within this distance of the centre

BACKGROUND = "#8C2A1E"  # cinnabar: the default palette's primary
CREAM = "#FBF7F0"  # the default palette's paper background (7.98:1 on cinnabar)
GOLD = "#E8C56E"  # the Gold palette's dark primary (5.13:1 on cinnabar)


def rect(x0, y0, x1, y1):
    return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]


def arc(cx, cy, r, a0, a1, steps=48):
    """Points on a circle from angle a0 to a1 (degrees; 0 = right, 90 = down)."""
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / steps)),
             cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / steps))) for i in range(steps + 1)]


# A shape: (fill colour, [outer contour, hole contour, ...]). Holes are transparent.
def concept_a():
    """Open book with a small cross above it."""
    return [
        (CREAM, [[(33, 57), (51.5, 61), (51.5, 80), (33, 76)]]),  # left page
        (CREAM, [[(56.5, 61), (75, 57), (75, 76), (56.5, 80)]]),  # right page
        (GOLD, [rect(51, 26, 57, 51)]),  # cross: upright
        (GOLD, [rect(44.5, 32, 63.5, 38)]),  # cross: beam
    ]


def concept_b():
    """A single candle with its flame."""
    flame = arc(54, 40, 8.5, -20, 200) + [(54, 23.5)]  # teardrop: round base, point on top
    return [
        (GOLD, [flame]),
        (CREAM, [rect(52.5, 47.5, 55.5, 52)]),  # wick
        (CREAM, [rect(46, 52, 62, 77)]),  # candle
        (CREAM, [rect(42, 77, 66, 81.5)]),  # holder
    ]


def concept_c():
    """A cross cut out of a round-topped church window."""
    window = arc(54, 42, 18, 180, 360) + [(72, 78), (36, 78)]
    cross = [(51, 31), (57, 31), (57, 41), (65, 41), (65, 47), (57, 47), (57, 70), (51, 70),
             (51, 47), (43, 47), (43, 41), (51, 41)]
    return [(CREAM, [window, cross])]


def concept_d():
    """Α and Ω drawn from shapes (no font)."""
    alpha = [(37, 38), (41, 38), (51.5, 70), (45.5, 70), (43.2, 62.5), (34.8, 62.5), (32.5, 70), (26.5, 70)]
    alpha_hole = [(39, 47), (41.8, 57), (36.2, 57)]
    cx, cy, ro, ri, gap = 69, 53, 13, 7.5, 28  # omega: a thick ring open at the bottom
    foot_top = 64.5
    outer = arc(cx, cy, ro, 90 + gap, 450 - gap)
    inner = arc(cx, cy, ri, 450 - gap, 90 + gap)
    # Drop both ring ends straight onto the feet, so no wedge of background shows between them.
    ring = ([(outer[0][0], foot_top)] + outer + [(outer[-1][0], foot_top), (inner[0][0], foot_top)]
            + inner + [(inner[-1][0], foot_top)])
    shapes = [
        (CREAM, [alpha, alpha_hole]),
        (CREAM, [ring]),
        (CREAM, [rect(57, 64.5, 66.5, 70)]),  # omega: left foot
        (CREAM, [rect(71.5, 64.5, 81, 70)]),  # omega: right foot
    ]
    # Raised 2 units so the feet stay inside the safe circle.
    return [(fill, [[(x, y - 2) for x, y in c] for c in contours]) for fill, contours in shapes]


CONCEPTS = {
    "A": ("Open book with a gold cross above it", concept_a),
    "B": ("A single cream candle with a gold flame", concept_b),
    "C": ("A cross cut out of a round-topped church window", concept_c),
    "D": ("Α and Ω monogram drawn from plain shapes", concept_d),
}


def check(name, shapes):
    assert len(shapes) <= 5, f"{name}: {len(shapes)} shapes"
    for _, contours in shapes:
        for x, y in (p for c in contours for p in c):
            r = math.hypot(x - CANVAS / 2, y - CANVAS / 2)
            assert r <= SAFE_RADIUS + 1e-6, f"{name}: point ({x:.1f},{y:.1f}) at r={r:.1f}"


def svg_path(contours):
    return " ".join("M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in c) + " Z" for c in contours)


def write_svgs(key, shapes):
    paths = "\n".join(f'  <path fill="{fill}" fill-rule="evenodd" d="{svg_path(c)}"/>' for fill, c in shapes)
    head = f'<svg xmlns="http://www.w3.org/2000/svg" width="{CANVAS}" height="{CANVAS}" viewBox="0 0 {CANVAS} {CANVAS}">'
    (OUT / f"concept_{key}_foreground.svg").write_text(f"{head}\n{paths}\n</svg>\n", encoding="utf-8")
    (OUT / f"concept_{key}_background.svg").write_text(
        f'{head}\n  <rect width="{CANVAS}" height="{CANVAS}" fill="{BACKGROUND}"/>\n</svg>\n', encoding="utf-8")


def render(shapes, size):
    """The full 108 canvas (background + foreground) at size×size, anti-aliased by supersampling."""
    big = size * 8
    k = big / CANVAS
    img = Image.new("RGBA", (big, big), BACKGROUND)
    for fill, contours in shapes:
        layer = Image.new("L", (big, big), 0)
        d = ImageDraw.Draw(layer)
        d.polygon([(x * k, y * k) for x, y in contours[0]], fill=255)
        for hole in contours[1:]:
            d.polygon([(x * k, y * k) for x, y in hole], fill=0)
        img.paste(Image.new("RGBA", (big, big), fill), (0, 0), layer)
    return img.resize((size, size), Image.LANCZOS)


def mask(shape, size):
    """Launcher masks, drawn at 8× and scaled down."""
    big = size * 8
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == "circle":
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
    elif shape == "rounded square":
        d.rounded_rectangle([0, 0, big - 1, big - 1], radius=big * 0.18, fill=255)
    else:  # squircle: superellipse |x|^4 + |y|^4 = 1
        n, half = 4, big / 2
        pts = [(half + half * math.copysign(abs(math.cos(t)) ** (2 / n), math.cos(t)),
                half + half * math.copysign(abs(math.sin(t)) ** (2 / n), math.sin(t)))
               for t in (2 * math.pi * i / 720 for i in range(720))]
        d.polygon(pts, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def as_icon(shapes, size, shape):
    """What a launcher shows: the middle 72 of the 108 canvas, scaled to size, under a mask."""
    full = render(shapes, round(size * CANVAS / 72))
    off = (full.width - size) // 2
    visible = full.crop((off, off, off + size, off + size))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(visible, (0, 0), mask(shape, size))
    return out


def contact_sheet(all_shapes):
    masks = ["circle", "squircle", "rounded square"]
    cell, pad, label_w, head_h = 192, 24, 230, 60
    cols = len(masks) * 2
    width = label_w + cols * (cell + pad) + pad
    height = head_h + len(all_shapes) * (cell + pad) + pad
    sheet = Image.new("RGB", (width, height), "#EDEAE5")
    d = ImageDraw.Draw(sheet)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 18)
    bold = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    for i, m in enumerate(masks):
        x = label_w + i * 2 * (cell + pad)
        d.text((x, 18), f"{m}: 192 px | 48 px", font=font, fill="#333333")
    for row, (key, shapes) in enumerate(all_shapes.items()):
        y = head_h + row * (cell + pad)
        d.text((pad, y + cell // 2 - 30), f"Concept {key}", font=bold, fill="#222222")
        desc = CONCEPTS[key][0]
        words, line, lines = desc.split(), "", []
        for w in words:
            if d.textlength(line + " " + w, font=font) > label_w - 2 * pad:
                lines.append(line.strip()); line = ""
            line += " " + w
        lines.append(line.strip())
        for j, text in enumerate(lines):
            d.text((pad, y + cell // 2 + 4 + 22 * j), text, font=font, fill="#555555")
        for i, m in enumerate(masks):
            x = label_w + i * 2 * (cell + pad)
            sheet.paste(as_icon(shapes, 192, m), (x, y), as_icon(shapes, 192, m))
            small = as_icon(shapes, 48, m)
            sheet.paste(small, (x + cell + pad + (cell - 48) // 2, y + (cell - 48) // 2), small)
    sheet.save(OUT / "contact_sheet.png")


def main():
    all_shapes = {}
    for key, (_, make) in CONCEPTS.items():
        shapes = make()
        check(key, shapes)
        write_svgs(key, shapes)
        render(shapes, 432).save(OUT / f"concept_{key}_preview.png")
        all_shapes[key] = shapes
    contact_sheet(all_shapes)
    print("wrote", sorted(p.name for p in OUT.iterdir() if p.suffix in (".svg", ".png")))


if __name__ == "__main__":
    main()
