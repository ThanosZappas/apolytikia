#!/usr/bin/env python3
"""Launcher-icon drafts, round 2: a cross above the word «Ἀπολυτίκια».

Variants: three cross sizes on two backgrounds (cinnabar and the app's dark background), and
the five palettes of the app's settings (dark-mode accent colours) on the dark background.
The word is the real outline of GFS Artemisia Bold (SIL OFL), so the SVGs are pure vectors.
Everything stays inside a radius-31 circle on the 108×108 adaptive-icon canvas.

Needs fontTools; point ICON_PYLIB at a folder where it is installed:

    ICON_PYLIB=/path/to/pylib python3 -I icon_drafts/make_lettered.py
"""
import math
import os
import sys
from pathlib import Path

if os.environ.get("ICON_PYLIB"):
    sys.path.insert(0, os.environ["ICON_PYLIB"])

from fontTools.pens.basePen import BasePen  # noqa: E402
from fontTools.ttLib import TTFont  # noqa: E402
from PIL import Image, ImageChops, ImageDraw, ImageFont  # noqa: E402

OUT = Path(__file__).resolve().parent / "lettered"
FONT = "/usr/share/fonts/opentype/artemisia/GFSArtemisiaBold.otf"
WORD = "Ἀπολυτίκια"
CANVAS, CENTRE, SAFE_RADIUS = 108, 54, 31

CINNABAR = "#8C2A1E"  # default palette, light-mode accent
DARK = "#1A1512"  # the app's dark background (default palette)
CREAM = "#FBF7F0"
GOLD = "#E8C56E"
# Dark-mode accents of the palettes in Ρυθμίσεις (Palettes.kt).
PALETTES = {
    "Κιννάβαρι": "#F0A898",
    "Βυζαντινό μπλε": "#A9C2F2",
    "Ελιά": "#BCD08F",
    "Χρυσό": "#E8C56E",
    "Πορφύρα": "#E3A8D6",
}
# Latin cross: height, arm span, bar thickness.
CROSSES = {"small": (16, 11, 3.5), "medium": (22, 15, 4.5), "large": (28, 19, 5.5)}
WORD_WIDTH, GAP = 54, 5


class PolygonPen(BasePen):
    """Collects glyph contours as polygons, flattening curves."""

    def __init__(self, glyphset, transform):
        super().__init__(glyphset)
        self.transform, self.contours, self.current = transform, [], []

    def _pt(self, p):
        return self.transform(*p)

    def _moveTo(self, p):
        self.current = [self._pt(p)]

    def _lineTo(self, p):
        self.current.append(self._pt(p))

    def _curveToOne(self, p1, p2, p3):
        p0 = self._getCurrentPoint()
        for i in range(1, 13):
            t = i / 12
            x = (1 - t) ** 3 * p0[0] + 3 * (1 - t) ** 2 * t * p1[0] + 3 * (1 - t) * t ** 2 * p2[0] + t ** 3 * p3[0]
            y = (1 - t) ** 3 * p0[1] + 3 * (1 - t) ** 2 * t * p1[1] + 3 * (1 - t) * t ** 2 * p2[1] + t ** 3 * p3[1]
            self.current.append(self._pt((x, y)))

    def _qCurveToOne(self, p1, p2):
        p0 = self._getCurrentPoint()
        for i in range(1, 9):
            t = i / 8
            x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
            y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
            self.current.append(self._pt((x, y)))

    def _closePath(self):
        if self.current:
            self.contours.append(self.current)
        self.current = []

    _endPath = _closePath


def word_contours(width, top):
    """The word's outline as polygons, `width` units wide, its top at y=`top`, centred."""
    font = TTFont(FONT)
    glyphs, cmap, hmtx = font.getGlyphSet(), font.getBestCmap(), font["hmtx"]
    names = [cmap[ord(ch)] for ch in WORD]
    # Measure in font units with an identity transform first.
    pen = PolygonPen(glyphs, lambda x, y: (x, y))
    x = 0
    for name in names:
        start = len(pen.contours)
        glyphs[name].draw(pen)
        pen.contours[start:] = [[(px + x, py) for px, py in c] for c in pen.contours[start:]]
        x += hmtx[name][0]
    xs = [p[0] for c in pen.contours for p in c]
    ys = [p[1] for c in pen.contours for p in c]
    scale = width / (max(xs) - min(xs))
    x0 = CENTRE - width / 2
    contours = [[(x0 + (px - min(xs)) * scale, top + (max(ys) - py) * scale) for px, py in c] for c in pen.contours]
    return contours, (max(ys) - min(ys)) * scale


def cross_contours(height, span, bar, top):
    beam = top + height * 0.3
    return [
        [(CENTRE - bar / 2, top), (CENTRE + bar / 2, top), (CENTRE + bar / 2, top + height), (CENTRE - bar / 2, top + height)],
        [(CENTRE - span / 2, beam), (CENTRE + span / 2, beam), (CENTRE + span / 2, beam + bar), (CENTRE - span / 2, beam + bar)],
    ]


def fits(shapes):
    return all(math.hypot(x - CENTRE, y - CENTRE) <= SAFE_RADIUS
               for _, contours, _ in shapes for c in contours for x, y in c)


def design(cross, background, cross_colour, word_colour):
    """Shapes for one icon: [(fill, contours, even_odd)], cross above the word, group centred.

    The word is as wide as possible (at most WORD_WIDTH) while everything stays in the safe circle.
    """
    height, span, bar = CROSSES[cross]
    width = WORD_WIDTH
    while True:
        _, text_height = word_contours(width, 0)
        top = CENTRE - (height + GAP + text_height) / 2
        word, _ = word_contours(width, top + height + GAP)
        shapes = [(cross_colour, [c], False) for c in cross_contours(height, span, bar, top)]
        shapes.append((word_colour, word, True))
        if fits(shapes):
            return background, shapes
        width -= 0.5
        assert width > 30, f"{cross}: the word no longer fits"


def render(background, shapes, size):
    big = size * 8
    k = big / CANVAS
    img = Image.new("RGBA", (big, big), background)
    for fill, contours, even_odd in shapes:
        layer = Image.new("L", (big, big), 0)
        for contour in contours:
            one = Image.new("L", (big, big), 0)
            ImageDraw.Draw(one).polygon([(x * k, y * k) for x, y in contour], fill=255)
            # Even-odd (XOR) gives the letters their counters (o, α…).
            layer = ImageChops.logical_xor(layer.convert("1"), one.convert("1")).convert("L") if even_odd \
                else ImageChops.lighter(layer, one)
        img.paste(Image.new("RGBA", (big, big), fill), (0, 0), layer)
    return img.resize((size, size), Image.LANCZOS)


def mask(shape, size):
    big = size * 8
    m = Image.new("L", (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == "circle":
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
    elif shape == "rounded square":
        d.rounded_rectangle([0, 0, big - 1, big - 1], radius=big * 0.18, fill=255)
    else:  # squircle
        half = big / 2
        pts = [(half + half * math.copysign(abs(math.cos(t)) ** 0.5, math.cos(t)),
                half + half * math.copysign(abs(math.sin(t)) ** 0.5, math.sin(t)))
               for t in (2 * math.pi * i / 720 for i in range(720))]
        d.polygon(pts, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def as_icon(icon, size, shape):
    background, shapes = icon
    full = render(background, shapes, round(size * CANVAS / 72))
    off = (full.width - size) // 2
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(full.crop((off, off, off + size, off + size)), (0, 0), mask(shape, size))
    return out


def sheet(rows, path, title):
    masks = ["circle", "squircle", "rounded square"]
    cell, pad, label_w, head_h = 192, 24, 290, 90
    width = label_w + len(masks) * 2 * (cell + pad) + pad
    height = head_h + len(rows) * (cell + pad) + pad
    img = Image.new("RGB", (width, height), "#EDEAE5")
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 18)
    bold = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    d.text((pad, 14), title, font=bold, fill="#222222")
    for i, m in enumerate(masks):
        d.text((label_w + i * 2 * (cell + pad), 54), f"{m}: 192 px | 48 px", font=font, fill="#333333")
    for row, (name, lines, icon) in enumerate(rows):
        y = head_h + row * (cell + pad)
        d.text((pad, y + cell // 2 - 34), name, font=bold, fill="#222222")
        for j, line in enumerate(lines):
            d.text((pad, y + cell // 2 + 2 + 22 * j), line, font=font, fill="#555555")
        for i, m in enumerate(masks):
            x = label_w + i * 2 * (cell + pad)
            big = as_icon(icon, 192, m)
            img.paste(big, (x, y), big)
            small = as_icon(icon, 48, m)
            img.paste(small, (x + cell + pad + (cell - 48) // 2, y + (cell - 48) // 2), small)
    img.save(path)


def svg_path(contours):
    return " ".join("M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in c) + " Z" for c in contours)


def write_svgs(key, icon):
    background, shapes = icon
    head = f'<svg xmlns="http://www.w3.org/2000/svg" width="{CANVAS}" height="{CANVAS}" viewBox="0 0 {CANVAS} {CANVAS}">'
    body = "\n".join(f'  <path fill="{fill}" fill-rule="{"evenodd" if eo else "nonzero"}" d="{svg_path(c)}"/>'
                     for fill, c, eo in shapes)
    (OUT / f"{key}_foreground.svg").write_text(f"{head}\n{body}\n</svg>\n", encoding="utf-8")
    (OUT / f"{key}_background.svg").write_text(
        f'{head}\n  <rect width="{CANVAS}" height="{CANVAS}" fill="{background}"/>\n</svg>\n', encoding="utf-8")
    render(background, shapes, 432).save(OUT / f"{key}_preview.png")


def main():
    OUT.mkdir(exist_ok=True)
    size_rows = []
    for bg_name, bg in (("cinnabar", CINNABAR), ("dark", DARK)):
        for cross in CROSSES:
            key = f"{bg_name}_{cross}"
            icon = design(cross, bg, GOLD, CREAM)
            write_svgs(key, icon)
            size_rows.append((f"{cross} cross", [f"on {bg_name} {bg}", "gold cross, cream word"], icon))
    sheet(size_rows, OUT / "sheet_cross_sizes.png", "Cross sizes on cinnabar and on the app's dark background")

    colour_rows = []
    for i, (name, colour) in enumerate(PALETTES.items()):
        icon = design("medium", DARK, colour, colour)
        write_svgs(f"dark_palette_{i + 1}", icon)
        nickname = {"Χρυσό": "(κεχριμπάρι)", "Πορφύρα": "(λεβάντα)"}.get(name)
        lines = ([nickname] if nickname else []) + [colour]
        colour_rows.append((name, lines, icon))
    sheet(colour_rows, OUT / "sheet_palette_colours.png", "Palette colours from Ρυθμίσεις on the dark background")
    print("wrote", len(list(OUT.glob("*.svg"))), "SVGs and 2 sheets in", OUT)


if __name__ == "__main__":
    main()
