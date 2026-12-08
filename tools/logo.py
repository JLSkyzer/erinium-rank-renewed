"""Génère le logo du mod (icône carrée 512 px) : python tools/logo.py <sortie.png>

Écusson avec des chevrons de grade empilés et une étoile : rangs et hiérarchie.
Dessiné à 4x puis réduit (anti-crénelage). Sans texte, pour rester lisible en petite icône.
"""
import math
import sys

from PIL import Image, ImageDraw, ImageFilter

S = 4                      # suréchantillonnage
N = 512 * S                # côté de travail
BG_TOP, BG_BOTTOM = (34, 38, 78), (12, 14, 32)
GOLD_LIGHT, GOLD, GOLD_DARK = (255, 226, 140), (242, 190, 66), (176, 120, 28)
SHIELD_FILL_TOP, SHIELD_FILL_BOTTOM = (58, 52, 140), (30, 26, 84)


def vertical_gradient(size, top, bottom):
    w, h = size
    g = Image.new("RGB", (1, h))
    for y in range(h):
        t = y / (h - 1)
        g.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)))
    return g.resize((w, h))


def rounded_mask(size, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return m


def shield(cx, top, w, h, steps=120):
    """Écusson : haut légèrement bombé, flancs droits puis courbe jusqu'à la pointe."""
    pts = []
    half = w / 2
    # haut : arc léger de gauche à droite
    for i in range(steps + 1):
        x = -half + w * i / steps
        pts.append((cx + x, top + 0.06 * h * (x / half) ** 2))
    # flanc droit : droit sur 45 %, puis courbe vers la pointe
    straight = 0.45 * h
    pts.append((cx + half, top + straight))
    for i in range(1, steps + 1):
        t = i / steps
        x = half * math.cos(t * math.pi / 2) ** 1.15
        y = top + straight + (h - straight) * math.sin(t * math.pi / 2)
        pts.append((cx + x, y))
    # flanc gauche, symétrique, en remontant
    left = [(2 * cx - x, y) for x, y in reversed(pts[steps + 1:])]
    return pts + left


def chevron(cx, y, w, thick, depth):
    """Chevron pointe vers le haut : bande en V."""
    half = w / 2
    return [(cx - half, y + depth), (cx, y), (cx + half, y + depth),
            (cx + half, y + depth + thick), (cx, y + thick), (cx - half, y + depth + thick)]


def star(cx, cy, r_out, r_in, points=5, rot=-math.pi / 2):
    pts = []
    for i in range(points * 2):
        r = r_out if i % 2 == 0 else r_in
        a = rot + i * math.pi / points
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def main(out):
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    bg = vertical_gradient((N, N), BG_TOP, BG_BOTTOM).convert("RGBA")
    img.paste(bg, (0, 0), rounded_mask((N, N), 96 * S))

    cx = N / 2
    outer = shield(cx, 70 * S, 360 * S, 390 * S)
    inner = shield(cx, 92 * S, 316 * S, 344 * S)

    # ombre portée de l'écusson
    shadow = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).polygon([(x, y + 14 * S) for x, y in outer], fill=(0, 0, 0, 140))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(14 * S)))

    d = ImageDraw.Draw(img)
    d.polygon(outer, fill=GOLD_DARK)
    d.polygon(shield(cx, 76 * S, 348 * S, 378 * S), fill=GOLD)
    # intérieur en dégradé
    fill = vertical_gradient((N, N), SHIELD_FILL_TOP, SHIELD_FILL_BOTTOM).convert("RGBA")
    m = Image.new("L", (N, N), 0)
    ImageDraw.Draw(m).polygon(inner, fill=255)
    img.paste(fill, (0, 0), m)

    # chevrons : du plus lumineux (haut) au plus sombre (bas), découpés dans l'écusson
    marks = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    dm = ImageDraw.Draw(marks)
    for i, col in enumerate([GOLD_LIGHT, GOLD, GOLD_DARK]):
        y = (218 + i * 56) * S
        dm.polygon(chevron(cx, y, 196 * S, 34 * S, 62 * S), fill=col)
    dm.polygon(star(cx, 160 * S, 38 * S, 16 * S), fill=GOLD_LIGHT)  # étoile du grade
    clipped = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    clipped.paste(marks, (0, 0), Image.composite(marks.getchannel("A"), Image.new("L", (N, N), 0), m))
    img.alpha_composite(clipped)

    img.resize((512, 512), Image.LANCZOS).save(out)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "logo.png")
