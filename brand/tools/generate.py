#!/usr/bin/env python3
"""Generates every Momo vector asset from one shared character definition.

Run from the repository root:  python3 brand/tools/generate.py
Standard library only. Edit the geometry here, not the generated files.
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

CREAM, SHADE, CHARCOAL = "#F8ECD6", "#EDD7B1", "#22272B"
TEAL, TEAL_LIGHT, CORAL = "#136B64", "#5FD0C6", "#F29A8A"
SLATE, SLATE_HI, WHITE = "#46545A", "#8B999F", "#FFFFFF"

# IBM Plex Sans SemiBold "Momo", outlined (SIL OFL 1.1). Filled in by the setup step.
WORDMARK_PATH = "M82 0V698H228L333 500L408 357H411L485 500L589 698H735V0H610V386V496H607L553 390L408 126L265 389L210 501H207V386V0ZM1098 -12Q1024 -12 969.5 21.5Q915 55 885.5 116.5Q856 178 856 262Q856 346 885.5 406.5Q915 467 969.5 500.5Q1024 534 1098 534Q1173 534 1227.5 500.5Q1282 467 1311.5 406.5Q1341 346 1341 262Q1341 178 1311.5 116.5Q1282 55 1227.5 21.5Q1173 -12 1098 -12ZM1098 91Q1149 91 1178 122.5Q1207 154 1207 213V310Q1207 369 1178 400Q1149 431 1098 431Q1049 431 1019.5 400Q990 369 990 310V213Q990 154 1019.5 122.5Q1049 91 1098 91ZM1582 0H1454V522H1582V435H1587Q1602 476 1635.5 505Q1669 534 1727 534Q1781 534 1820.5 508Q1860 482 1878 429H1880Q1894 472 1936 503Q1978 534 2040 534Q2116 534 2158 480.5Q2200 427 2200 330V0H2072V317Q2072 373 2051.5 401Q2031 429 1988 429Q1963 429 1940.5 419.5Q1918 410 1904.5 391.5Q1891 373 1891 345V0H1763V317Q1763 373 1742 401Q1721 429 1679 429Q1655 429 1632.5 419.5Q1610 410 1596 391.5Q1582 373 1582 345ZM2549 -12Q2475 -12 2420.5 21.5Q2366 55 2336.5 116.5Q2307 178 2307 262Q2307 346 2336.5 406.5Q2366 467 2420.5 500.5Q2475 534 2549 534Q2624 534 2678.5 500.5Q2733 467 2762.5 406.5Q2792 346 2792 262Q2792 178 2762.5 116.5Q2733 55 2678.5 21.5Q2624 -12 2549 -12ZM2549 91Q2600 91 2629 122.5Q2658 154 2658 213V310Q2658 369 2629 400Q2600 431 2549 431Q2500 431 2470.5 400Q2441 369 2441 310V213Q2441 154 2470.5 122.5Q2500 91 2549 91Z"
WORDMARK_W = 2831

# ---------------------------------------------------------------- character
# All coordinates are on a 240 x 240 grid. Both forms share BODY, PLEATS and face positions.
BODY = ("M50 196 C30 188 24 170 28 150 C35 112 66 94 86 76 C92 70 96 64 96 58 "
        "C98 47 108 47 111 54 C112 40 128 40 129 54 C132 47 142 47 144 58 "
        "C144 64 148 70 154 76 C174 94 205 112 212 150 C216 170 210 188 190 196 "
        "C170 208 70 208 50 196 Z")
UNDERSIDE = "M32 170 C60 194 180 194 208 170 C206 182 200 191 190 196 C170 208 70 208 50 196 C40 191 35 182 32 170 Z"
PLEATS = ["M111 55 C111 70 110 82 106 94", "M129 55 C129 70 130 82 134 94",
          "M97 62 C94 78 84 90 70 99", "M143 62 C146 78 156 90 170 99"]


def P(d, fill=None, stroke=None, w=0, alpha=1.0):
    return dict(d=d, fill=fill, stroke=stroke, w=w, alpha=alpha)


def ellipse(cx, cy, rx, ry, **kw):
    d = (f"M{cx - rx} {cy} A{rx} {ry} 0 1 0 {cx + rx} {cy} "
         f"A{rx} {ry} 0 1 0 {cx - rx} {cy} Z")
    return P(d, **kw)


def line(d, color=CHARCOAL, w=5, alpha=1.0):
    return P(d, stroke=color, w=w, alpha=alpha)


def face(expr, ink, shine):
    """Eyes and mouth. `ink` is charcoal on cream, teal on the display."""
    L, R, y = 94, 146, 140
    eyes, mouth = [], []

    def dot(x, yy=y, rx=8, ry=10):
        return [ellipse(x, yy, rx, ry, fill=ink),
                ellipse(x + 3, yy - 4, 2.5, 2.5, fill=shine)]

    def smile_eye(x):
        return line(f"M{x - 10} {y + 3} Q{x} {y - 11} {x + 10} {y + 3}", ink)

    def flat_eye(x):
        return line(f"M{x - 9} {y} L{x + 9} {y}", ink)

    def half_eye(x):
        return P(f"M{x - 9} {y - 1} L{x + 9} {y - 1} C{x + 9} {y + 11} {x - 9} {y + 11} {x - 9} {y - 1} Z", fill=ink)

    smile = line(f"M111 154 Q120 163 129 154", ink, 4)
    flat = line("M112 157 L128 157", ink, 4)

    if expr == "idle":
        eyes, mouth = dot(L) + dot(R), [smile]
    elif expr == "listening":
        eyes, mouth = dot(L, rx=9, ry=11) + dot(R, rx=9, ry=11), [ellipse(120, 158, 4, 4, fill=ink)]
    elif expr == "thinking":
        eyes, mouth = dot(L + 4, y - 5) + dot(R + 4, y - 5), [line("M112 158 L126 155", ink, 4)]
    elif expr == "happy":
        eyes = [smile_eye(L), smile_eye(R)]
        mouth = [P("M108 152 C110 170 130 170 132 152 Z", fill=ink)]
    elif expr == "curious":
        eyes = dot(L, ry=10) + dot(R, y - 3, 10, 12) + [line("M136 119 Q147 113 158 119", ink, 4)]
        mouth = [ellipse(121, 158, 4, 5, fill=ink)]
    elif expr == "confused":
        eyes = dot(L) + dot(R, rx=6, ry=7) + [line("M84 122 L104 126", ink, 4), line("M136 122 Q146 116 156 122", ink, 4)]
        mouth = [line("M108 158 q6 -6 12 0 t12 0", ink, 4)]
    elif expr == "approval":
        eyes = dot(L) + dot(R) + [line("M84 123 Q94 118 104 120", ink, 4), line("M136 120 Q146 118 156 123", ink, 4)]
        mouth = [flat]
    elif expr == "working":
        eyes = [P(f"M{x - 8} {y - 7} h16 a4 4 0 0 1 4 4 v6 a4 4 0 0 1 -4 4 h-16 a4 4 0 0 1 -4 -4 v-6 a4 4 0 0 1 4 -4 Z", fill=ink) for x in (L, R)]
        mouth = [line("M112 156 Q120 161 128 156", ink, 4)]
    elif expr == "paused":
        eyes, mouth = [flat_eye(L), flat_eye(R)], [flat]
    elif expr == "completed":
        eyes, mouth = [smile_eye(L), smile_eye(R)], [line("M108 153 Q120 168 132 153", ink, 4)]
    elif expr == "error":
        eyes = dot(L, y + 2, 7, 8) + dot(R, y + 2, 7, 8) + [line("M84 126 L102 119", ink, 4), line("M138 119 L156 126", ink, 4)]
        mouth = [line("M110 161 Q120 151 130 161", ink, 4)]
    elif expr == "offline":
        eyes, mouth = [half_eye(L), half_eye(R)], [flat]
    else:
        raise ValueError(expr)
    return eyes + mouth


def extras(expr, color):
    """Small cue outside the face so states survive at a glance."""
    if expr == "listening":
        return [line("M214 98 q10 14 0 28", color), line("M226 88 q18 24 0 48", color)]
    if expr == "thinking":
        return [ellipse(178, 62, 6, 6, fill=color), ellipse(194, 46, 8, 8, fill=color), ellipse(214, 26, 10, 10, fill=color)]
    if expr == "curious":
        return [line("M186 50 C188 36 212 36 210 52 C208 62 198 61 198 72", color, 6), ellipse(198, 86, 4, 4, fill=color)]
    if expr == "approval":
        return [ellipse(198, 58, 22, 22, fill="#FFB454", stroke=CHARCOAL, w=4), line("M198 46 L198 61", w=6), ellipse(198, 70, 3.5, 3.5, fill=CHARCOAL)]
    if expr == "paused":
        return [line("M192 48 L192 74", color, 8), line("M210 48 L210 74", color, 8)]
    if expr == "completed":
        return [ellipse(198, 58, 22, 22, fill=TEAL), line("M187 58 L195 66 L210 50", WHITE, 6)]
    if expr == "error":
        return [P("M44 92 C36 104 34 108 34 113 A10 10 0 0 0 54 113 C54 108 52 104 44 92 Z", fill="#8CC4E8", stroke=CHARCOAL, w=3)]
    if expr == "offline":
        return [line("M180 66 C186 56 210 56 216 66", color, 6), line("M189 78 C193 73 203 73 207 78", color, 6),
                ellipse(198, 89, 4, 4, fill=color), line("M180 90 L216 46", color, 6)]
    return []


def momo(expr="idle", form="cozy", dark=False, cues=True, limbs=True):
    """Returns the layered primitives for Momo."""
    edge, cue = CHARCOAL, (TEAL_LIGHT if dark else TEAL)
    active = form == "active"
    s = []
    if active:  # headband sits behind the body, so the pleats stay visible
        s.append(line("M36 146 C30 22 210 22 204 146", SLATE_HI if dark else CHARCOAL, 9))
    if limbs:
        s += [ellipse(90, 203, 17, 11, fill=CREAM, stroke=edge, w=5),
              ellipse(150, 203, 17, 11, fill=CREAM, stroke=edge, w=5),
              ellipse(30, 170, 11, 14, fill=CREAM, stroke=edge, w=5),
              ellipse(210, 170, 11, 14, fill=CREAM, stroke=edge, w=5)]
    s += [P(BODY, fill=CREAM), P(UNDERSIDE, fill=SHADE), P(BODY, stroke=edge, w=5)]
    s += [line(d, edge, 4) for d in PLEATS]
    if active:
        s.append(P("M84 113 H156 C172 113 182 123 182 139 V149 C182 165 172 175 156 175 H84 "
                   "C68 175 58 165 58 149 V139 C58 123 68 113 84 113 Z", fill=CHARCOAL, stroke=TEAL, w=4))
        s += face(expr, TEAL_LIGHT, WHITE)
        s += [ellipse(62, 185, 8, 4, fill=CORAL, alpha=0.8), ellipse(178, 185, 8, 4, fill=CORAL, alpha=0.8)]
        for x in (34, 206):  # ear cups
            s += [ellipse(x, 144, 15, 24, fill=SLATE if dark else CHARCOAL, stroke=SLATE_HI if dark else CHARCOAL, w=3),
                  ellipse(x, 144, 6, 13, stroke=TEAL_LIGHT, w=3)]
        s.append(ellipse(120, 47, 3.5, 3.5, fill=TEAL_LIGHT, stroke=TEAL, w=2))
    else:
        s += [ellipse(70, 156, 12, 7, fill=CORAL, alpha=0.75), ellipse(170, 156, 12, 7, fill=CORAL, alpha=0.75)]
        s += face(expr, CHARCOAL, WHITE)
    if cues:
        s += extras(expr, cue)
    return s


# ---------------------------------------------------------------- writers
def num(v):
    return f"{v:g}"


def svg_shapes(shapes):
    out = []
    for p in shapes:
        a = [f'd="{p["d"]}"', f'fill="{p["fill"] or "none"}"']
        if p["stroke"]:
            a += [f'stroke="{p["stroke"]}"', f'stroke-width="{num(p["w"])}"',
                  'stroke-linecap="round"', 'stroke-linejoin="round"']
        if p["alpha"] < 1:
            a.append(f'opacity="{p["alpha"]}"')
        out.append(f'<path {" ".join(a)}/>')
    return "".join(out)


def write(rel, text):
    f = ROOT / rel
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text + "\n")


def svg(rel, body, w, h, label, bg=None):
    back = f'<rect width="{w}" height="{h}" fill="{bg}"/>' if bg else ""
    write(rel, f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" '
               f'role="img" aria-label="{label}">{back}{body}</svg>')


def g(shapes, x=0, y=0, k=1):
    return f'<g transform="translate({num(x)} {num(y)}) scale({num(k)})">{svg_shapes(shapes)}</g>'


def word(x, baseline, size, color):
    k = size / 1000
    return f'<path transform="translate({num(x)} {num(baseline)}) scale({num(k)} {num(-k)})" fill="{color}" d="{WORDMARK_PATH}"/>'


def vector(rel, shapes, viewport, dp, group=None, even_odd=False):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             f'    android:width="{dp}dp" android:height="{dp}dp"',
             f'    android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">']
    if group:
        k, tx, ty = group
        lines.append(f'  <group android:scaleX="{k}" android:scaleY="{k}" android:translateX="{tx}" android:translateY="{ty}">')
    for p in shapes:
        a = [f'android:pathData="{p["d"]}"']
        if p["fill"]:
            a.append(f'android:fillColor="{p["fill"]}"')
            if p["alpha"] < 1:
                a.append(f'android:fillAlpha="{p["alpha"]}"')
            if even_odd:
                a.append('android:fillType="evenOdd"')
        if p["stroke"]:
            a += [f'android:strokeColor="{p["stroke"]}"', f'android:strokeWidth="{num(p["w"])}"',
                  'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        lines.append("  <path " + " ".join(a) + "/>")
    if group:
        lines.append("  </group>")
    lines.append("</vector>")
    write(rel, "\n".join(lines))


def icon_shapes(expr="idle"):
    """Simplified mark: no limbs, two pleats, larger features."""
    s = [P(BODY, fill=CREAM), P(BODY, stroke=CHARCOAL, w=7)]
    s += [line(d, CHARCOAL, 6) for d in PLEATS[:2]]
    s += [ellipse(70, 160, 14, 9, fill=CORAL), ellipse(170, 160, 14, 9, fill=CORAL),
          ellipse(92, 140, 11, 13, fill=CHARCOAL), ellipse(148, 140, 11, 13, fill=CHARCOAL),
          line("M108 160 Q120 171 132 160", CHARCOAL, 6)]
    return s


def mono_shapes(color=CHARCOAL):
    """One-colour silhouette with pleats, eyes and mouth cut out (even-odd)."""
    holes = ["M108 62 Q116 80 108 96 Q106 79 108 62 Z", "M132 62 Q124 80 132 96 Q134 79 132 62 Z",
             ellipse(92, 140, 11, 13)["d"], ellipse(148, 140, 11, 13)["d"],
             "M106 160 Q120 178 134 160 Q120 168 106 160 Z"]
    return [P(" ".join([BODY] + holes), fill=color)]


EXPRESSIONS = [("idle", "Idle", "cozy"), ("listening", "Listening", "cozy"), ("thinking", "Thinking", "cozy"),
               ("happy", "Happy", "cozy"), ("curious", "Curious", "cozy"), ("confused", "Confused", "cozy"),
               ("approval", "Waiting for approval", "cozy"), ("working", "Working", "active"),
               ("paused", "Paused", "cozy"), ("completed", "Task completed", "cozy"),
               ("error", "Error", "cozy"), ("offline", "Offline", "cozy")]


def label(x, y, text, color, size=15, weight=400):
    return (f'<text x="{x}" y="{y}" text-anchor="middle" fill="{color}" font-size="{size}" font-weight="{weight}" '
            f'font-family="\'IBM Plex Sans\', system-ui, sans-serif">{text}</text>')


def build():
    themes = [("light", False, CHARCOAL, "#FBF7EF"), ("dark", True, "#F1EEE8", "#141617")]
    for name, dark, ink, bg in themes:
        for form in ("cozy", "active"):
            expr = "idle" if form == "cozy" else "working"
            svg(f"mascot/momo-{form}-{name}.svg", svg_shapes(momo(expr, form, dark, cues=False)), 240, 240,
                f"{form.title()} Momo")
        lock = g(momo(cues=False), 0, 0, 0.7) + word(184, 122, 96, ink)
        svg(f"logo/momo-logo-{name}.svg", lock, int(184 + WORDMARK_W * 0.096 + 16), 168, "Momo logo")
        svg(f"logo/momo-wordmark-{name}.svg", word(8, 82, 96, ink), int(WORDMARK_W * 0.096 + 16), 100, "Momo")

        cells = []
        for i, (key, title, form) in enumerate(EXPRESSIONS):
            x, y = 20 + (i % 4) * 250, 20 + (i // 4) * 270
            cells.append(g(momo(key, form, dark), x + 5, y) + label(x + 125, y + 252, title, ink))
        svg(f"expressions/expression-sheet-{name}.svg", "".join(cells), 1040, 830,
            "Momo expression sheet, twelve states", bg)

        steps = ["1 Cozy", "2 Soft glow", "3 Steam", "4 Display and headphones", "5 Active"]
        frames = []
        for i, title in enumerate(steps):
            x = 20 + i * 250
            accent = TEAL_LIGHT if dark else TEAL
            back = []
            if i in (1, 2, 3):
                back = [ellipse(120, 132, 116, 104, fill=TEAL_LIGHT, alpha=[0, .14, .2, .12][i])]
            if i == 4:
                shapes = momo("working", "active", dark, cues=False)
            elif i == 3:
                shapes = momo("working", "active", dark, cues=False)
                for p in shapes:
                    if p["stroke"] == TEAL_LIGHT or (p["stroke"] == TEAL):
                        p["alpha"] = 0.35
            else:
                shapes = momo("idle" if i == 0 else "listening" if i == 1 else "paused", "cozy", dark, cues=False)
            steam = []
            if i in (2, 3):
                steam = [line("M66 62 c-12 -12 10 -18 -2 -32", accent, 6, .7), line("M174 62 c12 -12 -10 -18 2 -32", accent, 6, .7),
                         line("M120 30 c-10 -8 8 -14 -2 -22", accent, 6, .7)]
            frames.append(g(back + shapes + steam, x, 20) + label(x + 120, 286, title, ink))
        svg(f"transformation/momo-transformation-{name}.svg", "".join(frames), 1260, 305,
            "Cozy Momo transforming into Active Momo in five frames", bg)

    for key, title, form in EXPRESSIONS:
        svg(f"expressions/momo-{key}.svg", svg_shapes(momo(key, form)), 240, 240, f"Momo: {title}")

    svg("logo/momo-icon.svg", svg_shapes(icon_shapes()), 240, 240, "Momo icon")
    svg("logo/momo-icon-mono.svg",
        svg_shapes(mono_shapes()).replace("<path ", '<path fill-rule="evenodd" '), 240, 240, "Momo one-colour icon")

    res = "android/res"
    vector(f"{res}/drawable/momo_cozy.xml", momo(cues=False), 240, 160)
    vector(f"{res}/drawable/momo_active.xml", momo("working", "active", cues=False), 240, 160)
    vector(f"{res}/drawable-night/momo_cozy.xml", momo(dark=True, cues=False), 240, 160)
    vector(f"{res}/drawable-night/momo_active.xml", momo("working", "active", True, cues=False), 240, 160)
    for key, _, form in EXPRESSIONS:
        for folder, dark in (("drawable", False), ("drawable-night", True)):
            vector(f"{res}/{folder}/momo_expr_{key}.xml", momo(key, form, dark), 240, 160)

    # Launcher: 108dp canvas, art kept inside the 66dp safe circle.
    k = 0.28
    place = (k, round(54 - 120 * k, 2), round(54 - 122 * k, 2))
    vector(f"{res}/drawable/ic_launcher_foreground.xml", icon_shapes(), 108, 108, place)
    vector(f"{res}/drawable/ic_launcher_monochrome.xml", mono_shapes("#000000"), 108, 108, place, even_odd=True)
    write(f"{res}/values/ic_launcher_background.xml",
          '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
          f'  <color name="ic_launcher_background">{TEAL}</color>\n</resources>')
    adaptive = ('<?xml version="1.0" encoding="utf-8"?>\n'
                '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                '  <background android:drawable="@color/ic_launcher_background"/>\n'
                '  <foreground android:drawable="@drawable/ic_launcher_foreground"/>\n'
                '  <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>\n'
                '</adaptive-icon>')
    write(f"{res}/mipmap-anydpi-v26/ic_launcher.xml", adaptive)
    write(f"{res}/mipmap-anydpi-v26/ic_launcher_round.xml", adaptive)

    # Launcher preview under common masks.
    fg = g(icon_shapes(), place[1], place[2], k)
    masks = ['<circle cx="54" cy="54" r="36"/>', '<rect x="18" y="18" width="72" height="72" rx="20"/>',
             '<rect x="18" y="18" width="72" height="72" rx="8"/>']
    out = []
    for i, m in enumerate(masks):
        out.append(f'<clipPath id="m{i}">{m}</clipPath><g transform="translate({i * 90 - 9} -9)">'
                   f'<g clip-path="url(#m{i})"><rect width="108" height="108" fill="{TEAL}"/>{fg}</g></g>')
    svg("logo/launcher-preview.svg", "".join(out), 270, 90, "Launcher icon under circle, squircle and square masks")


if __name__ == "__main__":
    build()
