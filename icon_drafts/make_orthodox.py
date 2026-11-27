#!/usr/bin/env python3
"""Launcher-icon drafts, round 3: a large Orthodox cross above a white «Ἀπολυτίκια».

The cross takes each palette's accent colour (Ρυθμίσεις); the word is white, slightly
emboldened (an outline stroke in the same colour) and letter-spaced so it holds up at small
sizes. One extra row shows the word in capitals for comparison. Same 108 canvas and radius-31
safe circle as before; shapes stay ≤ 5 (4 cross bars + the word).

    ICON_PYLIB=/path/to/pylib python3 -I icon_drafts/make_orthodox.py
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import make_lettered as base  # noqa: E402  (also puts fontTools on sys.path)
from fontTools.ttLib import TTFont  # noqa: E402
from PIL import Image, ImageChops, ImageDraw, ImageFilter  # noqa: E402

OUT = base.OUT.parent / "orthodox"
WHITE = "#FFFFFF"
CENTRE, SAFE = base.CENTRE, base.SAFE_RADIUS
STROKE = 0.35  # outline added around the letters, in canvas units (fake bold)
TRACKING = 0.06  # extra space between letters, as a fraction of the font size
GAP = 4.5


def word_contours(text, width, top):
    """Letter outlines of `text` with extra tracking, `width` wide, top at `top`, centred."""
    font = TTFont(base.FONT)
    glyphs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font["hmtx"]
    upm = font["head"].unitsPerEm
    pen = base.PolygonPen(glyphs, lambda x, y: (x, y))
    x = 0
    for ch in text:
        name = cmap[ord(ch)]
        start = len(pen.contours)
        glyphs[name].draw(pen)
        pen.contours[start:] = [[(px + x, py) for px, py in c] for c in pen.contours[start:]]
        x += hmtx[name][0] + TRACKING * upm
    xs = [p[0] for c in pen.contours for p in c]
    ys = [p[1] for c in pen.contours for p in c]
    scale = width / (max(xs) - min(xs))
    x0 = CENTRE - width / 2
    contours = [[(x0 + (px - min(xs)) * scale, top + (max(ys) - py) * scale) for px, py in c] for c in pen.contours]
    return contours, (max(ys) - min(ys)) * scale


def orthodox_cross(top, height=28, bar=4.6):
    """Three-bar Orthodox cross: titulus, main beam, and the footrest slanting down to the right."""
    def rect(x0, y0, x1, y1):
        return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]

    upright = rect(CENTRE - bar / 2, top, CENTRE + bar / 2, top + height)
    titulus = rect(CENTRE - 5, top + 3.4, CENTRE + 5, top + 3.4 + bar * 0.75)
    beam = rect(CENTRE - 10.5, top + 9.5, CENTRE + 10.5, top + 9.5 + bar)
    # Footrest: higher on the viewer's left, lower on the right.
    fy, half, tilt, t = top + 20.5, 6.5, 2.1, bar * 0.72
    foot = [(CENTRE - half, fy - tilt), (CENTRE + half, fy + tilt), (CENTRE + half, fy + tilt + t), (CENTRE - half, fy - tilt + t)]
    return [upright, titulus, beam, foot]


def fits(shapes):
    return all(math.hypot(x - CENTRE, y - CENTRE) <= SAFE - (STROKE / 2 if stroked else 0)
               for _, contours, _, stroked in shapes for c in contours for x, y in c)


def design(cross_colour, text="Ἀπολυτίκια", background=base.DARK):
    cross_height = 28
    width = 58
    while True:
        _, text_height = word_contours(text, width, 0)
        top = CENTRE - (cross_height + GAP + text_height) / 2
        word, _ = word_contours(text, width, top + cross_height + GAP)
        shapes = [(cross_colour, [c], False, False) for c in orthodox_cross(top, cross_height)]
        shapes.append((WHITE, word, True, True))
        if fits(shapes):
            return background, shapes
        width -= 0.5


def render(background, shapes, size):
    big = size * 8
    k = big / base.CANVAS
    img = Image.new("RGBA", (big, big), background)
    for fill, contours, even_odd, stroked in shapes:
        layer = Image.new("L", (big, big), 0)
        for contour in contours:
            one = Image.new("L", (big, big), 0)
            ImageDraw.Draw(one).polygon([(x * k, y * k) for x, y in contour], fill=255)
            # Even-odd (XOR) gives the letters their counters; cross bars simply overlap.
            layer = ImageChops.logical_xor(layer.convert("1"), one.convert("1")).convert("L") if even_odd \
                else ImageChops.lighter(layer, one)
        if stroked:  # grow the letters by half the stroke on every side
            radius = max(1, round(STROKE / 2 * k))
            layer = layer.filter(ImageFilter.MaxFilter(2 * radius + 1))
        img.paste(Image.new("RGBA", (big, big), fill), (0, 0), layer)
    return img.resize((size, size), Image.LANCZOS)


def as_icon(icon, size, shape):
    background, shapes = icon
    full = render(background, shapes, round(size * base.CANVAS / 72))
    off = (full.width - size) // 2
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(full.crop((off, off, off + size, off + size)), (0, 0), base.mask(shape, size))
    return out


def write_svgs(key, icon):
    background, shapes = icon
    c = base.CANVAS
    head = f'<svg xmlns="http://www.w3.org/2000/svg" width="{c}" height="{c}" viewBox="0 0 {c} {c}">'
    parts = []
    for fill, contours, even_odd, stroked in shapes:
        stroke = f' stroke="{fill}" stroke-width="{STROKE}" stroke-linejoin="round"' if stroked else ""
        parts.append(f'  <path fill="{fill}" fill-rule="{"evenodd" if even_odd else "nonzero"}"{stroke} '
                     f'd="{base.svg_path(contours)}"/>')
    (OUT / f"{key}_foreground.svg").write_text(f"{head}\n" + "\n".join(parts) + "\n</svg>\n", encoding="utf-8")
    (OUT / f"{key}_background.svg").write_text(
        f'{head}\n  <rect width="{c}" height="{c}" fill="{background}"/>\n</svg>\n', encoding="utf-8")
    render(background, shapes, 432).save(OUT / f"{key}_preview.png")


def main():
    OUT.mkdir(exist_ok=True)
    base.as_icon = as_icon  # the shared sheet layout draws with this module's renderer
    rows = []
    nick = {"Χρυσό": "(κεχριμπάρι)", "Πορφύρα": "(λεβάντα)"}
    for i, (name, colour) in enumerate(base.PALETTES.items()):
        icon = design(colour)
        write_svgs(f"orthodox_{i + 1}", icon)
        rows.append((name, ([nick[name]] if name in nick else []) + [f"cross {colour}", "word white"], icon))
    caps = design(base.PALETTES["Κιννάβαρι"], text="ΑΠΟΛΥΤΙΚΙΑ")
    write_svgs("orthodox_capitals", caps)
    rows.append(("Capitals", ["ΑΠΟΛΥΤΙΚΙΑ, for", "comparison"], caps))
    base.sheet(rows, OUT / "sheet_orthodox.png", "Large Orthodox cross in the palette colours, white word, dark background")
    print("wrote", len(list(OUT.glob("*.svg"))), "SVGs and the sheet in", OUT)


if __name__ == "__main__":
    main()
