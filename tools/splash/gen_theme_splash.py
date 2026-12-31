"""Generates the themes' own splash animations (3.14.0): for each look of Vice, Elemental and AnimeHero one animated
vector, res/drawable/splash_<look>.xml, and the colours they use, res/values*/colors_splash.xml.

The plain Forge theme keeps the anvil (gen_splash.py). The system plays these before the app runs: MainActivity names
the splash of the chosen theme for the next start (setSplashScreenTheme, res/values/themes.xml). What happens after the
splash, the curtain that opens onto the main screen, is drawn by the app (ui/theme/Entrance.kt).

Usage (from the repository root):
    pip install fonttools uharfbuzz brotli
    # Roboto Black, e.g. from the npm package @fontsource/roboto@5: files/roboto-latin-900-normal.woff
    python3 tools/splash/gen_theme_splash.py --font roboto-latin-900-normal.woff

Rules of the format, kept by this script and SplashDrawablesTest:
- The viewport is 288 x 288 and the system shows only the circle of r = 96 around (144, 144). The word must fit into it.
- Everything ends by TOTAL_MS (windowSplashScreenAnimationDuration); the last picture stays until the app is ready.
- Android trims only the first contour of a path, so a line drawn by trimming is one contour.
- A property has one value before its first animator starts: key() writes that value into the drawing itself.
"""
import argparse
import math
import os
import sys

import gen_splash as base

TOTAL_MS = 1340
CX, CY = 144.0, 144.0
fmt = base.fmt

EASE = {
    "lin": "@android:interpolator/linear",
    "dq": "@android:interpolator/decelerate_quad",
    "dc": "@android:interpolator/decelerate_cubic",
    "aq": "@android:interpolator/accelerate_quad",
    "ad": "@android:interpolator/accelerate_decelerate",
    "os": "@android:interpolator/overshoot",
}

PROPS = {
    "r": "rotation", "sx": "scaleX", "sy": "scaleY", "tx": "translateX", "ty": "translateY",
    "fa": "fillAlpha", "sa": "strokeAlpha", "ts": "trimPathStart", "te": "trimPathEnd", "to": "trimPathOffset",
    "d": "pathData",
}


class Look:
    """One splash: its name, its ground (light, dark), and the colours that differ between light and dark."""

    def __init__(self, name, ground, about):
        self.name, self.about = name, about
        self.colors = {f"splash_{name}": ground}
        self.nodes, self.count = [], 0

    def color(self, value):
        """A colour, or a pair (light, dark) that becomes a resource."""
        if isinstance(value, str):
            return full(value)
        for key, known in self.colors.items():
            if known == value and key != f"splash_{self.name}":
                return f"@color/{key}"
        key = f"splash_{self.name}_{len(self.colors)}"
        self.colors[key] = value
        return f"@color/{key}"


def full(value):
    return "#FF" + value[1:] if len(value) == 7 else value


class Node:
    def __init__(self, kind, attrs, children=(), gradient=None):
        self.kind, self.attrs, self.children, self.gradient = kind, attrs, list(children), gradient
        self.keys = []

    def key(self, prop, *steps):
        """Keyframes: (ms, value), then (ms, value, ease) each. The first value is the drawing's own."""
        for p in {"s": ("sx", "sy")}.get(prop, (prop,)):
            name = PROPS[p]
            self.attrs[f"android:{name}"] = steps[0][1] if p == "d" else fmt(steps[0][1])
            for (t0, v0, *_), (t1, v1, ease) in zip(steps, steps[1:]):
                if t1 > TOTAL_MS:
                    sys.exit(f"{name} ends at {t1} ms, after {TOTAL_MS}")
                if v0 != v1:
                    self.keys.append((name, v0, v1, t0, t1 - t0, ease))
        return self

    def along(self, route, start, end, ease):
        """A group carried along [route] (absolute path data that begins with "Mx,y")."""
        x, y = route[1:].split(" ")[0].split(",")
        self.attrs["android:translateX"], self.attrs["android:translateY"] = x, y
        self.keys.append(("route", route, None, start, end - start, ease))
        return self


def group(*children, px=0, py=0, **attrs):
    a = {}
    if px or py:
        a["android:pivotX"], a["android:pivotY"] = fmt(px), fmt(py)
    for k, v in attrs.items():
        a[f"android:{PROPS[k]}"] = fmt(v)
    return Node("group", a, children)


def clip(d):
    return Node("clip-path", {"android:pathData": d})


def shape(d, fill, fa=None, **attrs):
    a = {"android:pathData": d}
    if fa is not None:
        a["android:fillAlpha"] = fmt(fa)
    return Node("path", a, gradient=fill if isinstance(fill, dict) else None) if isinstance(fill, dict) else \
        Node("path", {**a, "fill": fill})


def line(d, color, width, sa=None, **trim):
    a = {"android:pathData": d, "stroke": color, "android:strokeWidth": fmt(width),
         "android:strokeLineCap": "round", "android:strokeLineJoin": "round"}
    if sa is not None:
        a["android:strokeAlpha"] = fmt(sa)
    for k, v in trim.items():
        a[f"android:{PROPS[k]}"] = fmt(v)
    return Node("path", a)


def linear(x0, y0, x1, y1, *stops):
    return {"type": "linear", "startX": fmt(x0), "startY": fmt(y0), "endX": fmt(x1), "endY": fmt(y1), "stops": stops}


def radial(x, y, r, *stops):
    return {"type": "radial", "centerX": fmt(x), "centerY": fmt(y), "gradientRadius": fmt(r), "stops": stops}


# ---------------------------------------------------------------------------------------------------------------------
# Shapes


def circle(x, y, r):
    return f"M{fmt(x - r)},{fmt(y)} a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2 * r)},0 a{fmt(r)},{fmt(r)} 0 1,0 {fmt(-2 * r)},0 Z"


def ellipse(x, y, rx, ry):
    return (f"M{fmt(x - rx)},{fmt(y)} a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(2 * rx)},0 "
            f"a{fmt(rx)},{fmt(ry)} 0 1,0 {fmt(-2 * rx)},0 Z")


def rect(x0, y0, x1, y1):
    return f"M{fmt(x0)},{fmt(y0)} L{fmt(x1)},{fmt(y0)} L{fmt(x1)},{fmt(y1)} L{fmt(x0)},{fmt(y1)} Z"


def polygon(points, close=True):
    return "M" + " L".join(f"{fmt(x)},{fmt(y)}" for x, y in points) + (" Z" if close else "")


def star(x, y, r, points=5, inner=.45, turn=0.0):
    pts = []
    for i in range(points * 2):
        a = -math.pi / 2 + turn + i * math.pi / points
        q = r if i % 2 == 0 else r * inner
        pts.append((x + math.cos(a) * q, y + math.sin(a) * q))
    return polygon(pts)


def mirrored(half, axis=CX):
    """A closed outline from its right half: absolute "M", "C" and "L" points from the top to the bottom of the axis."""
    pts = [(x, y) for x, y in half]
    return pts + [(2 * axis - x, y) for x, y in reversed(pts[:-1])]


def quad(p0, p1, p2, t):
    return tuple((1 - t) ** 2 * a + 2 * (1 - t) * t * b + t * t * c for a, b, c in zip(p0, p1, p2))


def frond(x, y, angle, length):
    """A palm leaf: its rib curves over and the lower edge is fringed."""
    a = math.radians(angle)
    top = (x, y)
    end = (x + math.cos(a) * length, y + math.sin(a) * length * .62 + length * .42)
    bend = (x + math.cos(a) * length * .62, y + math.sin(a) * length * .85 - length * .12)
    upper = [quad(top, bend, end, i / 6) for i in range(7)]
    teeth = []
    n = 7
    for i in range(n, 0, -1):
        for back, hang in ((0.0, .30), (.09, .06)):
            t = max(0.0, i / n - back)
            px, py = quad(top, bend, end, t)
            teeth.append((px + math.cos(a) * 1.0, py + length * hang * math.sin(math.pi * min(1, t * .85 + .1))))
    return polygon(upper + teeth)


def palm(x, y, height, lean, leaf):
    tx, ty = x + lean, y - height
    trunk = (f"M{fmt(x - 2.4)},{fmt(y)} Q{fmt(x + lean * .15 - 1.6)},{fmt(y - height * .55)} {fmt(tx - 1)},{fmt(ty)} "
             f"L{fmt(tx + 1)},{fmt(ty)} Q{fmt(x + lean * .25 + 1.6)},{fmt(y - height * .5)} {fmt(x + 2.6)},{fmt(y)} Z")
    leaves = [frond(tx, ty, a, leaf * k) for a, k in ((-168, 1), (-140, 1.08), (-105, .85), (-62, .9), (-32, 1.08), (-6, 1))]
    return trunk, leaves


# ---------------------------------------------------------------------------------------------------------------------
# The word


def word(font, width, baseline):
    letters = base.letters_for(font, width, baseline)
    worst = max(math.dist((x, y), (CX, CY)) for l in letters
                for x in (l["box"][0], l["box"][2]) for y in (l["box"][1], l["box"][3]))
    if worst > 94:
        sys.exit(f"{os.path.basename(font)}: the word leaves the circle ({worst:.1f} > 94)")
    top = min(l["box"][1] for l in letters)
    bottom = max(l["box"][3] for l in letters)
    for l in letters:
        l["cx"], l["cy"] = (l["box"][0] + l["box"][2]) / 2, (top + bottom) / 2
    return letters, top, bottom


# ---------------------------------------------------------------------------------------------------------------------
# The looks


def vice(fonts):
    k = Look("vice", ("#FDE6F0", "#150736"), "the sun rises between two palms and the neon name lights up")
    horizon, sun = 150, (144, 122)
    warm = linear(0, 78, 0, 166, (0, ("#FFD77A", "#FFE37A")), (.5, ("#FF9A7B", "#FF8F6B")), (1, ("#F0508F", "#FF3D87")))
    k.nodes.append(shape(circle(144, 128, 92), radial(144, 132, 92, (0, ("#66FF9FC0", "#80C22E9E")), (1, ("#00FF9FC0", "#00C22E9E"))), fa=0)
                   .key("fa", (60, 0), (620, 1, "dq")))
    # The sun: slices of a disc, thinner towards the water.
    r, slices, top = 46, [], sun[1] - 46
    for offset, height in ((4, 1.8), (13, 2.6), (22, 3.4), (31, 4.2), (39, 5)):
        slices.append((top, sun[1] + offset))
        top = sun[1] + offset + height
    slices.append((top, sun[1] + r))
    bands = []
    for a, b in slices:
        if b <= a:
            continue
        xa, xb = (math.sqrt(max(0, r * r - (y - sun[1]) ** 2)) for y in (a, b))
        big = 1 if a < sun[1] - 1 and b > sun[1] else 0
        bands.append(f"M{fmt(144 - xa)},{fmt(a)} A{r},{r} 0 0,0 {fmt(144 - xb)},{fmt(b)} L{fmt(144 + xb)},{fmt(b)} "
                     f"A{r},{r} 0 0,0 {fmt(144 + xa)},{fmt(a)} Z" if not big else
                     f"M144,{fmt(sun[1] - r)} A{r},{r} 0 0,0 {fmt(144 - xb)},{fmt(b)} L{fmt(144 + xb)},{fmt(b)} "
                     f"A{r},{r} 0 0,0 144,{fmt(sun[1] - r)} Z")
    k.nodes.append(group(clip(rect(40, 40, 248, horizon)), group(shape(" ".join(bands), warm)).key("ty", (40, 80), (660, 0, "dc"))))
    # The sea: the horizon runs out from the middle, then the reflections.
    neon = ("#0E8FA6", "#5CE7FF")
    k.nodes.append(group(line(f"M62,{horizon} L226,{horizon}", neon, 2), px=144, py=horizon, sx=0).key("sx", (0, 0), (420, 1, "dc")))
    for i, (y, w, c) in enumerate(((156.5, 78, "#FF8F6B"), (162, 52, "#FF6F8B"), (167.5, 64, "#FF4F93"))):
        k.nodes.append(group(line(f"M{144 - w / 2},{y} L{144 + w / 2},{y}", c, 2.2), px=144, py=y, sx=0)
                       .key("sx", (360 + 60 * i, 0), (680 + 60 * i, 1, "os")))
    leafy = ("#2D7F8E", "#0B0322")
    for x, h, lean, leaf, start in ((88, 62, 9, 27, 170), (203, 48, -8, 22, 260)):
        trunk, leaves = palm(x, horizon + 5, h, lean, leaf)
        tx, ty = x + lean, horizon + 5 - h
        crown = group(*[shape(d, leafy) for d in leaves], px=tx, py=ty).key("s", (start + 120, .1), (start + 520, 1, "os"))
        k.nodes.append(group(shape(trunk, leafy), crown, px=x, py=horizon + 5)
                       .key("sy", (start, 0), (start + 380, 1, "os")).key("r", (start + 380, 0), (start + 700, 2.5 if x < 144 else -2.5, "ad"),
                                                                           (TOTAL_MS, 0, "ad")))
    # The name is written from the left, then flickers like a neon tube.
    letters, t, b = word(fonts["yellowtail"], 120, 208)
    whole = " ".join(l["d"] for l in letters)
    ink = linear(84, 0, 204, 0, (0, ("#C2186B", "#FF5FA8")), (1, ("#C24A0E", "#FFA860")))
    name = [line(whole, neon, 4.2, sa=0).key("sa", (900, 0), (930, .5, "dq"), (985, .08, "aq"), (1030, .55, "dq"), (1075, .15, "aq"),
                                             (1120, .5, "dq"), (TOTAL_MS, .28, "dq")),
            shape(whole, ink)]
    k.nodes.append(group(clip(rect(-100, 160, 70, 236)), group(*name).key("tx", (520, 0), (1000, -150, "ad"))).key("tx", (520, 0), (1000, 150, "ad")))
    return k


FLAME_A = ("M144,62 C151,88 184,101 184,137 C184,160 167,174 144,174 C121,174 104,160 104,137 "
           "C104,119 117,111 121,94 C128,101 132,105 134,110 C140,96 143,82 144,62 Z")
FLAME_B = ("M150,64 C153,90 181,98 185,133 C187,159 168,174 144,174 C120,174 102,160 103,134 "
           "C104,117 113,111 114,96 C124,101 130,107 133,113 C142,99 147,84 150,64 Z")
FLAME_C = ("M138,65 C149,86 186,103 183,139 C182,160 166,174 144,174 C122,174 106,160 105,139 "
           "C104,121 120,112 126,92 C130,101 133,104 135,109 C138,95 139,83 138,65 Z")


def flicker(node, start):
    return node.key("d", (start, FLAME_A), (start + 210, FLAME_B, "ad"), (start + 430, FLAME_C, "ad"), (TOTAL_MS, FLAME_A, "ad"))


def rising(k, letters, colors, start, step, drop, hot=None, ease="os", length=300):
    """The letters come up one after another; [hot] is a colour they cool down from."""
    top = min(l["box"][1] for l in letters)
    bottom = max(l["box"][3] for l in letters)
    fill = linear(0, top, 0, bottom, *colors)
    for i, l in enumerate(letters):
        at = start + step * i
        parts = [shape(l["d"], fill, fa=0).key("fa", (at, 0), (at + 110, 1, "dq"))]
        if hot:
            parts.append(shape(l["d"], hot, fa=0).key("fa", (at, 0), (at + 60, 1, "ad"), (at + 380, 0, "dq")))
        k.nodes.append(group(*parts).key("ty", (at, drop), (at + length, 0, ease)))


def fire(fonts):
    k = Look("fire", ("#FFF4EC", "#120605"), "an ember lands and the flame stands up")
    k.nodes.append(shape(circle(144, 132, 88), radial(144, 138, 88, (0, ("#66FFB070", "#99C23A08")), (1, ("#00FFB070", "#00C23A08"))), fa=0)
                   .key("fa", (150, 0), (560, 1, "dq"), (820, .75, "ad"), (1080, 1, "ad"), (TOTAL_MS, .85, "ad")))
    k.nodes.append(group(shape(circle(0, 0, 4), ("#F0641A", "#FFC04D"), fa=1).key("fa", (210, 1), (300, 0, "aq")))
                   .along("M118,60 C128,84 150,116 144,166", 0, 215, "aq"))
    k.nodes.append(group(line(ellipse(144, 170, 30, 7), ("#F0641A", "#FFB03A"), 2, sa=0).key("sa", (200, 1), (520, 0, "dq")), px=144, py=170)
                   .key("s", (200, .1), (520, 1.5, "dq")))
    outer = linear(0, 62, 0, 174, (0, ("#FF8A4D", "#F0641A")), (1, ("#D93A12", "#A32608")))
    middle = linear(0, 90, 0, 174, (0, ("#FFB04D", "#FFA02E")), (1, ("#F0641A", "#F0641A")))
    core = linear(0, 112, 0, 174, (0, ("#FFF2C2", "#FFF0B0")), (1, ("#FFC24D", "#FFB03A")))
    for fill, scale, start in ((outer, 1.0, 190), (middle, .68, 270), (core, .40, 350)):
        flame = flicker(shape(FLAME_A, fill), start + 330)
        k.nodes.append(group(group(flame, px=144, py=174, sx=scale, sy=scale), px=144, py=174)
                       .key("sx", (start, 0), (start + 380, 1, "os")).key("sy", (start, 0), (start + 430, 1, "os")))
    for i, (x, y, dx, r) in enumerate(((112, 120, -14, 2.2), (170, 104, 12, 2.6), (128, 92, -8, 1.6), (182, 132, 14, 1.8),
                                       (150, 80, 10, 2), (104, 146, -12, 1.6))):
        at = 520 + 75 * i
        k.nodes.append(group(shape(circle(0, 0, r), ("#F0641A", "#FFC861"), fa=0)
                             .key("fa", (at, 0), (at + 70, 1, "dq"), (at + 430, 0, "aq")))
                       .along(f"M{x},{y} C{x + dx},{y - 14} {x - dx},{y - 30} {x + dx},{y - 48}", at, at + 430, "dq"))
    letters, t, b = word(fonts["roboto"], 110, 211)
    rising(k, letters, ((0, ("#F0641A", "#FFD27A")), (.5, ("#C8410E", "#FF8A2E")), (1, ("#8E2A06", "#C93A0A"))), 640, 36, 12, hot=("#FFC24D", "#FFF6D8"))
    return k


DROP = "M144,60 C152,84 180,104 180,134 A36,36 0 0,1 108,134 C108,104 136,84 144,60 Z"


def wave(y, height, length, phase, right=330.0, left=-40.0, floor=190.0):
    """A sea from [left] to [right]: smooth quarter waves down to [floor]."""
    d, x, up = f"M{fmt(left)},{fmt(floor)} L{fmt(left)},{fmt(y)}", left, phase
    while x < right:
        d += f" q{fmt(length / 4)},{fmt(-height if up else height)} {fmt(length / 2)},0"
        x += length / 2
        up = not up
    return d + f" L{fmt(x)},{fmt(floor)} Z"


def water(fonts):
    k = Look("water", ("#F1FAFF", "#03101C"), "a drop falls, rings run out and the big drop fills")
    k.nodes.append(shape(circle(144, 128, 88), radial(144, 128, 88, (0, ("#6697D7F1", "#800B628F")), (1, ("#0097D7F1", "#000B628F"))), fa=0)
                   .key("fa", (240, 0), (700, 1, "dq")))
    blue = ("#1C93C8", "#5CC8F5")
    k.nodes.append(group(group(shape(DROP, blue), px=144, py=134, sx=.24, sy=.27), ty=-100).key("ty", (0, -92), (290, 26, "aq"))
                   .key("sx", (280, 1), (300, 0, "lin")))
    for i, (start, size) in enumerate(((290, 1.0), (400, .74), (520, .5))):
        k.nodes.append(group(line(ellipse(144, 168, 74, 15), blue, 2.4 - .4 * i, sa=0).key("sa", (start - 1, 0), (start, .95, "lin"), (start + 620, 0, "dq")),
                             px=144, py=168).key("s", (start, .08), (start + 620, size, "dc")))
    for dx, up, r in ((-26, 34, 2.4), (-12, 46, 2), (13, 44, 2.6), (27, 30, 1.8)):
        k.nodes.append(group(group(shape(circle(144, 164, r), blue, fa=0).key("fa", (290, 0), (300, 1, "lin"), (600, 1, "lin"), (640, 0, "lin")))
                             .key("ty", (290, 0), (440, -up, "dq"), (640, 4, "aq"))).key("tx", (290, 0), (640, dx, "lin")))
    body = [clip(DROP),
            shape(rect(100, 50, 188, 180), ("#D8F0FB", "#052338")),
            group(shape(wave(104, 5, 62, True), ("#97D7F1", "#0B628F"))).key("tx", (380, 0), (TOTAL_MS, -46, "lin")).key("ty", (400, 78), (1060, 0, "dc")),
            group(shape(wave(114, 6, 74, False), linear(0, 108, 0, 172, (0, ("#5CBDE6", "#2BB3DB")), (1, ("#0F78AE", "#0B5E96")))))
            .key("tx", (380, -40), (TOTAL_MS, 0, "lin")).key("ty", (440, 74), (1120, 0, "dc"))]
    k.nodes.append(group(group(*body), line(DROP, blue, 3), line("M121,136 C121,147 127,154 135,157", ("#FFFFFF", "#CDEFFF"), 3.4, te=0)
                         .key("te", (760, 0), (1000, 1, "dq")), px=144, py=170).key("s", (340, 0), (760, 1, "os")))
    letters, t, b = word(fonts["roboto"], 110, 212)
    rising(k, letters, ((0, ("#3EADDC", "#BDEBFF")), (.5, ("#1580B8", "#4FBCEB")), (1, ("#0A5C8C", "#1A7FB3"))), 640, 40, 17, ease="os", length=420)
    return k


def earth(fonts):
    k = Look("earth", ("#FBF8EF", "#0B0F08"), "the ground cracks and a sprout grows out of it")
    k.nodes.append(group(shape(circle(144, 116, 56), ("#33A3B774", "#404E662C")), px=144, py=116).key("s", (0, 0), (520, 1, "dc")))
    soil = linear(0, 154, 0, 182, (0, ("#8A6B3C", "#5B4526")), (1, ("#6A4E28", "#33260F")))
    k.nodes.append(group(shape("M72,172 C92,152 120,150 144,150 C168,150 196,152 216,172 C196,184 92,184 72,172 Z", soil), px=144, py=172)
                   .key("sx", (0, 0), (300, 1, "os")).key("sy", (0, 0), (340, 1, "os")))
    dark = ("#3E2C12", "#120C04")
    for d in ("M144,151 L140,157 L145,162 L141,170", "M143,153 L152,158 L158,157 L164,164", "M142,155 L133,158 L128,165"):
        k.nodes.append(line(d, dark, 1.8, te=0).key("te", (180, 0), (380, 1, "dq")))
    for dx, up in ((-22, 20), (-10, 30), (11, 28), (24, 18), (3, 36)):
        k.nodes.append(group(group(shape(circle(144, 152, 1.9), ("#8A6B3C", "#8A6B3C"), fa=0).key("fa", (300, 0), (310, 1, "lin"), (560, 1, "lin"), (620, 0, "lin")))
                             .key("ty", (300, 0), (430, -up, "dq"), (620, 6, "aq"))).key("tx", (300, 0), (620, dx, "lin")))
    stem = ("#5E8A2C", "#86B24A")
    k.nodes.append(line("M144,154 C141,138 147,122 144,98", stem, 4.4, te=0).key("te", (300, 0), (700, 1, "dc")))
    leaf = linear(104, 0, 184, 0, (0, ("#7FA84A", "#7FAE45")), (1, ("#A9CB66", "#B7DB74")))
    vein = ("#4E7A1F", "#4E7A2C")
    for d, rib, px, py, at in (
            ("M144,134 C124,134 102,120 96,96 C120,94 141,108 144,134 Z", "M142,131 C130,120 118,110 106,103", 144, 134, 520),
            ("M145,122 C145,100 162,80 190,76 C190,100 170,121 145,122 Z", "M148,119 C160,106 170,96 181,86", 145, 122, 620),
            ("M144,100 C133,90 134,74 144,60 C154,74 155,90 144,100 Z", "M144,96 L144,72", 144, 100, 730)):
        k.nodes.append(group(shape(d, leaf), line(rib, vein, 1.6, te=0).key("te", (at + 240, 0), (at + 480, 1, "dq")), px=px, py=py)
                       .key("s", (at, 0), (at + 420, 1, "os")).key("r", (at, 26 if px == 144 else -26), (at + 460, 0, "dc")))
    for i, (x, y, r) in enumerate(((92, 134, 2.2), (196, 122, 2.6), (112, 82, 1.8), (182, 148, 1.8), (166, 62, 2))):
        at = 700 + 60 * i
        k.nodes.append(group(shape(circle(x, y, r * 2.6), ("#33E0A020", "#40F2E27A"), fa=0).key("fa", (at, 0), (at + 200, 1, "dq"), (TOTAL_MS, .5, "ad")),
                             shape(circle(x, y, r), ("#E0A020", "#F2E27A"), fa=0).key("fa", (at, 0), (at + 200, 1, "dq"), (TOTAL_MS, .7, "ad")))
                       .key("ty", (at, 5), (TOTAL_MS, -3, "dq")))
    letters, t, b = word(fonts["roboto"], 110, 212)
    rows = Look("earth", ("", ""), "")
    rows.colors = k.colors
    rising(rows, letters, ((0, ("#7FA84A", "#C6E08A")), (.55, ("#5E7F2C", "#8FB54A")), (1, ("#6A4E28", "#8A6B3C"))), 640, 36, 24, ease="dc", length=360)
    k.nodes.append(group(clip(rect(70, 180, 218, b + 1)), *rows.nodes))
    return k


def air(fonts):
    k = Look("air", ("#F6F9FF", "#0B0D16"), "gusts curl through the clouds and blow the name in")
    pale = ("#D3DDF6", "#1D2440")
    for parts, dx, at in ((((104, 104, 17), (124, 96, 22), (146, 105, 17), (125, 110, 20)), -34, 0),
                          (((164, 150, 14), (181, 143, 18), (199, 151, 14), (181, 154, 16)), 34, 90)):
        puff = " ".join(circle(x, y, r) for x, y, r in parts)
        k.nodes.append(group(shape(puff, pale, fa=0).key("fa", (at, 0), (at + 420, 1, "dq"))).key("tx", (at, dx), (TOTAL_MS, 0, "dc")))
    ink = ("#5A73BE", "#BECDFF")
    # Three gusts pass, then stay as the drawing of the wind.
    gusts = (("M66,112 C96,104 120,120 160,112 C186,107 192,82 174,76 C160,72 150,86 160,93", 4.4, 160, 1),
             ("M58,133 C98,126 130,142 176,133 C206,127 216,154 198,162 C184,167 174,154 183,147", 4.8, 60, 1),
             ("M84,154 C108,148 122,161 142,155 C158,151 162,170 150,175 C141,178 134,170 140,165", 3.8, 260, .8))
    for d, w, at, alpha in gusts:
        k.nodes.append(line(d, ink, w * .5, sa=.45, te=0, ts=0).key("te", (at, 0), (at + 420, 1, "ad")).key("ts", (at + 160, 0), (at + 600, 1, "ad")))
        k.nodes.append(line(d, ink, w, sa=alpha, te=0).key("te", (at + 260, 0), (at + 860, 1, "dc")))
    feather = [shape("M0,0 C6,-15 26,-24 46,-20 C40,-7 20,3 0,0 Z", linear(0, 0, 46, -20, (0, ("#8FA4E0", "#D7E1FF")), (1, ("#B79CE0", "#E3D5FF")))),
               line("M-8,4 C6,-2 22,-10 38,-17", ("#4059AD", "#7F92CE"), 1.6)]
    k.nodes.append(group(group(*feather).key("r", (0, 40), (340, -30, "ad"), (760, 24, "ad"), (TOTAL_MS, -6, "ad")))
                   .along("M40,150 C70,60 150,50 158,100 C164,140 112,142 108,112 C104,92 106,90 112,84", 0, 1240, "dc"))
    letters, t, b = word(fonts["roboto"], 110, 212)
    fill = linear(0, t, 0, b, (0, ("#7F92CE", "#FFFFFF")), (.5, ("#4F66B4", "#C9D6FF")), (1, ("#33458C", "#7F92CE")))
    for i, l in enumerate(reversed(letters)):
        at = 520 + 48 * i
        k.nodes.append(group(shape(l["d"], fill, fa=0).key("fa", (at, 0), (at + 200, 1, "dq")), px=l["cx"], py=b)
                       .key("tx", (at, -58), (at + 400, 0, "dc")).key("r", (at, -24), (at + 440, 0, "os")))
    return k


RONIN = (  # the theme's own ronin (ThemeArt.kt), on a sheet 200 wide and 384 high
    ("ink", "M66,196 L-24,250 L-20,258 L74,212 Z"),
    ("ink", "M92,40 C74,22 50,30 26,14 C36,34 28,44 6,44 C28,56 30,64 18,80 C44,74 66,72 90,62 Z"),
    ("ink", "M72,202 L150,202 C164,250 176,310 190,366 C172,374 150,374 134,368 C130,330 124,296 112,262 C104,298 96,334 90,370 "
            "C70,376 46,374 28,366 C44,310 60,252 72,202 Z"),
    ("ink", "M52,370 L88,372 L86,384 L46,384 Z M136,370 L172,370 L180,384 L136,384 Z M102,78 L120,78 L122,96 L100,96 Z "
            "M78,98 C94,88 128,88 142,98 C150,122 150,150 146,178 L150,206 L72,206 L76,176 C70,150 72,122 78,98 Z"),
    ("ink", "M80,98 C62,112 46,146 34,184 L70,200 C80,176 88,146 92,120 Z M140,98 C160,110 176,136 192,162 L164,186 C150,166 140,146 132,122 Z"),
    ("ink", "M88,52 C88,34 132,34 132,54 C132,70 124,84 112,86 C98,86 88,70 88,52 Z"),
    ("ink", "M82,64 C76,40 92,22 110,26 L106,14 L118,26 L128,16 L128,32 L142,30 L134,44 L144,54 L134,58 L136,74 L126,62 L118,72 "
            "L112,60 L102,74 L98,62 L90,78 Z"),
    ("scarf", "M88,86 C58,74 30,100 -16,82 C8,104 -8,118 -52,116 C-8,134 46,124 94,106 Z M86,94 C60,96 42,122 2,130 C34,136 66,124 92,108 Z"),
    ("red", "M72,196 L150,196 L152,212 L70,212 Z"),
    ("ink", "M176,170 C184,164 194,168 194,176 C194,184 184,188 178,184 Z"),
)
PETAL = "M0,-5 C4.4,-5 5,0 0,6 C-5,0 -4.4,-5 0,-5 Z"


def petals(k, color, spots, start, spread=60, turn=220):
    for i, (route, scale) in enumerate(spots):
        at = start + spread * i
        end = min(TOTAL_MS, at + 700)
        k.nodes.append(group(group(shape(PETAL, color, fa=0).key("fa", (at, 0), (at + 90, 1, "dq")), sx=scale, sy=scale)
                             .key("r", (at, 0), (end, turn if i % 2 else -turn, "dq"))).along(route, at, end, "dq"))


def ronin(fonts):
    k = Look("ronin", ("#FFF7EE", "#14080C"), "a red sun, one cut, and the sun falls apart")
    sun, slope = (144, 112), -.62
    k.nodes.append(shape(circle(144, 120, 90), radial(144, 116, 90, (0, ("#55F4604F", "#80A31B22")), (1, ("#00F4604F", "#00A31B22"))), fa=0)
                   .key("fa", (0, 0), (420, 1, "dq")))
    red = linear(0, 62, 0, 162, (0, ("#F4604F", "#FF5A4A")), (1, ("#D9303A", "#C01C2C")))

    def y(x, shift=0.0):
        return sun[1] + slope * (x - sun[0]) + shift

    halves = ((f"M20,{fmt(y(20))} L268,{fmt(y(268))} L268,-40 L20,-40 Z", 9, -9), (f"M20,{fmt(y(20))} L268,{fmt(y(268))} L268,260 L20,260 Z", -8, 8.5))
    whole = [group(clip(d), shape(circle(*sun, 50), red)).key("tx", (690, 0), (1000, dx, "dc")).key("ty", (690, 0), (1000, dy, "dc")) for d, dx, dy in halves]
    # Whole until the cut: two halves side by side would show a hairline between them.
    whole.append(shape(circle(*sun, 50), red).key("fa", (690, 1), (691, 0, "lin")))
    k.nodes.append(group(*whole, px=sun[0], py=sun[1]).key("s", (0, 0), (380, 1, "os")))
    colors = {"ink": ("#3A1418", "#0C0407"), "scarf": ("#FFF1E6", "#FFD9C7"), "red": ("#C4202B", "#E8483F")}
    man = [shape(d, colors[c]) for c, d in RONIN]
    blade = [shape("M186,168 C232,160 288,136 330,104 C296,146 240,176 190,180 Z", ("#8A6A66", "#FFE9DC")),
             shape("M184,162 L194,160 L198,184 L188,186 Z", colors["red"])]
    sword = group(*blade, px=186, py=174).key("r", (400, 52), (560, -16, "aq"), (900, 0, "dq"))
    s = .245
    k.nodes.append(group(group(shape("M66,176 C100,164 150,168 178,164 C200,161 214,166 224,172 C200,184 96,186 66,176 Z", colors["ink"]),
                               group(*man, sword, tx=144 - 112 * s, ty=168 - 376 * s, sx=s, sy=s)))
                   .key("ty", (120, 90), (440, 0, "dc")))
    cut = f"M54,{fmt(y(54))} L234,{fmt(y(234))}"
    for color, width, alpha in ((("#C4202B", "#FF6B5E"), 8, .45), (("#FFFFFF", "#FFFFFF"), 3.2, 1)):
        k.nodes.append(line(cut, color, width, sa=alpha, te=0, ts=0).key("te", (520, 0), (640, 1, "aq")).key("ts", (640, 0), (820, 1, "dq")))
    petals(k, ("#FF7C98", "#FF9FB0"), (("M176,84 C196,96 206,122 196,150", 1.0), ("M120,72 C100,88 92,112 100,140", .8), ("M160,60 C188,70 214,92 212,120", .7),
                                       ("M110,110 C92,120 80,132 78,148", 1.0), ("M190,110 C206,124 204,146 180,160", .8)), 640, 45)
    letters, t, b = word(fonts["bangers"], 112, 212)
    cy = (t + b) / 2
    name = [shape(" ".join(l["d"] for l in letters), linear(88, 0, 200, 0, (0, ("#C4202B", "#FF6B5E")), (1, ("#B8430C", "#FFB07A"))), fa=0)
            .key("fa", (720, 0), (820, 1, "dq"))]
    k.nodes.append(group(*name, px=144, py=cy).key("s", (720, 2.1), (900, .94, "aq"), (1040, 1, "os")).key("r", (720, -7), (900, 0, "aq")))
    return k


def star_mage(fonts):
    k = Look("star_mage", ("#F7F2FF", "#120A2E"), "a magic circle draws itself around the moon")
    cx, cy = 144, 114
    k.nodes.append(shape(circle(cx, cy, 88), radial(cx, cy, 88, (0, ("#66FFB3DE", "#996A35A8")), (1, ("#00FFB3DE", "#006A35A8"))), fa=0)
                   .key("fa", (100, 0), (700, 1, "dq")))
    rose, violet, gold = ("#D65CAA", "#FF8ACB"), ("#8C6EE6", "#B79CFF"), ("#E8A93A", "#FFE08A")
    ring = [line(circle(cx, cy, 61), rose, 2.4, te=0).key("te", (0, 0), (520, 1, "ad")),
            line(circle(cx, cy, 53), violet, 1.4, te=0).key("te", (80, 0), (600, 1, "ad"))]
    for i in range(10):
        a = math.tau * i / 10
        ring.append(shape(circle(cx + math.cos(a) * 57, cy + math.sin(a) * 57, 1.7), gold, fa=0).key("fa", (240 + 34 * i, 0), (330 + 34 * i, 1, "dq")))
    k.nodes.append(group(*ring, px=cx, py=cy).key("r", (0, -130), (TOTAL_MS, 12, "dc")))
    pts = [(cx + math.cos(-math.pi / 2 + math.tau * i * 3 / 8) * 53, cy + math.sin(-math.pi / 2 + math.tau * i * 3 / 8) * 53) for i in range(8)]
    k.nodes.append(group(line(polygon(pts), violet, 1.6, sa=.85, te=0).key("te", (220, 0), (800, 1, "ad")), px=cx, py=cy)
                   .key("r", (0, 90), (TOTAL_MS, 0, "dc")))
    k.nodes.append(group(shape(circle(cx, cy, 25), ("#FFF4FA", "#2B1558")), px=cx, py=cy).key("s", (520, 0), (800, 1, "os")))
    moon = "M152,93 A22,22 0 1,0 165,122 A17.5,17.5 0 1,1 152,93 Z"
    k.nodes.append(group(shape(moon, gold), shape(star(157, 107, 6.5), rose), px=cx, py=cy)
                   .key("s", (600, 0), (920, 1, "os")).key("r", (600, -80), (960, 0, "dc")))
    for i, (x, y, r) in enumerate(((84, 76, 8), (208, 84, 9), (76, 146, 6), (212, 150, 7), (144, 44 + 14, 6), (186, 62, 5))):
        at = 560 + 80 * i
        k.nodes.append(group(shape(star(x, y, r, 4, .28), gold if i % 2 else ("#D65CAA", "#FFFFFF")), px=x, py=y)
                       .key("s", (at, 0), (at + 200, 1.15, "dq"), (at + 360, .7, "ad")).key("r", (at, -40), (at + 360, 0, "dq")))
    letters, t, b = word(fonts["bangers"], 112, 213)
    fill = linear(88, 0, 200, 0, (0, ("#B5267E", "#FFE08A")), (.5, ("#A03A9A", "#FF8ACB")), (1, ("#5E4BB0", "#B79CFF")))
    for i, l in enumerate(letters):
        at = 740 + 34 * i
        k.nodes.append(group(shape(l["d"], fill), px=l["cx"], py=l["cy"]).key("s", (at, 0), (at + 320, 1, "os")).key("r", (at, -50), (at + 320, 0, "dc")))
    return k


def kitsune(fonts):
    k = Look("kitsune", ("#F4FBF8", "#061417"), "two foxfires light the mask of a fox")
    k.nodes.append(shape(circle(144, 118, 88), radial(144, 118, 88, (0, ("#668FE0D0", "#80176A66")), (1, ("#008FE0D0", "#00176A66"))), fa=0)
                   .key("fa", (120, 0), (620, 1, "dq")))
    wisp = "M0,-22 C3,-12 12,-6 12,5 A12,12 0 0,1 -12,5 C-12,-1 -7,-5 -6,-11 C-4,-9 -3,-7 -2,-5 C0,-10 1,-15 0,-22 Z"
    for x, at, lean in ((78, 40, 1), (210, 130, -1)):
        glow = shape(circle(0, 0, 27), radial(0, 0, 27, (0, ("#8026B8A4", "#8096FFE6")), (1, ("#0026B8A4", "#0096FFE6"))))
        fire_ = [glow, shape(wisp, linear(0, -22, 0, 17, (0, ("#5CD6C4", "#C8FFF2")), (1, ("#1F9C8E", "#2BB8A6")))),
                 group(shape(wisp, ("#EFFFFB", "#F2FFFC")), py=8, sx=.46, sy=.5)]
        k.nodes.append(group(group(*fire_, py=14).key("s", (at, 0), (at + 420, 1, "os")).key("r", (at + 200, 0), (at + 560, 9 * lean, "ad"), (at + 900, -7 * lean, "ad"),
                                                                                               (TOTAL_MS, 3 * lean, "ad")))
                       .along(f"M{x + 18 * lean},176 C{x - 12 * lean},160 {x + 10 * lean},140 {x},122", at, at + 760, "dc"))
    white, shade, red, black = ("#FFFFFF", "#FFF6E6"), ("#DCEBE6", "#E8DCC6"), ("#E1553F", "#D8432F"), ("#1F4B48", "#0A1F22")
    head = ("M144,92 C151,91 157,88 162,83 L187,56 C194,72 196,92 192,110 C190,132 168,152 144,172 "
            "C120,152 98,132 96,110 C92,92 94,72 101,56 L126,83 C131,88 137,91 144,92 Z")
    ears = "M170,86 L185,67 C189,79 190,90 188,100 C182,94 176,90 170,86 Z M118,86 L103,67 C99,79 98,90 100,100 C106,94 112,90 118,86 Z"
    mask = [line(head, ("#9CC9BF", "#03201F"), 3), shape(head, white),
            shape("M192,110 C190,132 168,152 144,172 C152,152 176,136 192,110 Z M96,110 C98,132 120,152 144,172 C136,152 112,136 96,110 Z", shade),
            shape(ears, red)]
    k.nodes.append(group(*mask, px=144, py=122).key("sx", (260, 0), (620, 1, "os")).key("sy", (260, .5), (600, 1, "dq")))
    # The face is painted once the mask is there.
    strokes = (("M155,127 C162,117 174,114 184,116 C178,125 166,131 155,127", black, 2.6, 560), ("M133,127 C126,117 114,114 104,116 C110,125 122,131 133,127", black, 2.6, 560),
               ("M158,121 C166,111 176,109 188,109", red, 2.8, 650), ("M130,121 C122,111 112,109 100,109", red, 2.8, 650),
               ("M166,143 C173,141 179,137 183,132", red, 2.6, 740), ("M122,143 C115,141 109,137 105,132", red, 2.6, 740),
               ("M161,150 C167,149 172,146 176,142", red, 2.4, 790), ("M127,150 C121,149 116,146 112,142", red, 2.4, 790))
    for d, c, w, at in strokes:
        k.nodes.append(line(d, c, w, te=0).key("te", (at, 0), (at + 220, 1, "dq")))
    k.nodes.append(group(shape("M144,97 C149,104 151,111 144,119 C137,111 139,104 144,97 Z", red), px=144, py=119).key("s", (700, 0), (960, 1, "os")))
    k.nodes.append(group(shape("M138,160 C141,157 147,157 150,160 C149,165 146,168 144,169 C142,168 139,165 138,160 Z", black), px=144, py=164)
                   .key("s", (640, 0), (860, 1, "os")))
    letters, t, b = word(fonts["bangers"], 112, 213)
    fill = linear(88, 0, 200, 0, (0, ("#B8430C", "#FF9D4D")), (1, ("#9A5B00", "#FFD08A")))
    for i, l in enumerate(letters):
        at = 700 + 38 * min(i, 7 - i)
        k.nodes.append(group(shape(l["d"], fill, fa=0).key("fa", (at, 0), (at + 160, 1, "dq")), px=l["cx"], py=l["cy"])
                       .key("s", (at, 1.7), (at + 340, 1, "dc")))
    return k


def picture(fonts):
    k = Look("picture", ("#F4F7FD", "#0C1018"), "speed lines, a flash, and a picture drops into its frame")
    cx, cy = 144, 114
    accent, second = ("#2F6BE8", "#5B93FF"), ("#7B4FE0", "#B79CFF")
    for i in range(24):
        a = math.tau * i / 24 + .06
        width = (.055, .03, .07, .04)[i % 4]
        inner = (62, 70, 58, 66)[i % 4]
        pts = [(cx + math.cos(a) * inner, cy + math.sin(a) * inner)] + [(cx + math.cos(a + w) * 150, cy + math.sin(a + w) * 150) for w in (-width, width)]
        at = 20 * (i % 6)
        k.nodes.append(group(shape(polygon(pts), accent if i % 3 else second, fa=0).key("fa", (at, 0), (at + 160, .5, "dq"), (TOTAL_MS, .22, "ad")), px=cx, py=cy)
                       .key("s", (at, 1.7), (at + 420, 1, "dc")))
    burst = polygon([(cx + math.cos(math.tau * i / 28) * (66 if i % 2 else 52), cy + math.sin(math.tau * i / 28) * (56 if i % 2 else 44)) for i in range(28)])
    k.nodes.append(group(shape(burst, linear(84, 60, 204, 168, (0, accent), (1, second))), px=cx, py=cy)
                   .key("s", (160, 0), (520, 1, "os")).key("r", (160, -30), (560, 0, "dc")))
    frame = [shape("M108,78 L180,78 L180,156 L108,156 Z", ("#33304060", "#66000000")),
             shape("M106,74 L182,74 L182,154 L106,154 Z", "#FFFFFF"),
             shape("M112,80 L176,80 L176,138 L112,138 Z", linear(0, 80, 0, 138, (0, "#5B93FF"), (1, "#FFC4DF"))),
             group(shape(circle(160, 98, 8), "#FFF0B8")).key("ty", (620, 34), (1040, 0, "dc")),
             shape("M112,138 L112,126 L130,106 L144,122 L154,112 L176,132 L176,138 Z", "#3A2C78"),
             shape("M112,138 L112,132 L126,122 L142,134 L150,128 L160,138 Z", "#241A52"),
             shape("M111.4,79.4 L176.6,79.4 L176.6,138.6 L111.4,138.6 Z", "#FFFFFF", fa=1).key("fa", (560, 1), (900, 0, "dq"))]
    k.nodes.append(group(*frame, px=cx, py=cy).key("s", (339, 0), (340, 2.1, "lin"), (560, .95, "aq"), (700, 1, "os"))
                   .key("r", (340, 24), (560, -7, "aq")).key("ty", (340, -70), (560, 0, "aq")))
    for i, (x, y, r) in enumerate(((88, 82, 9), (204, 92, 8), (92, 150, 7), (200, 150, 10))):
        at = 600 + 90 * i
        k.nodes.append(group(shape(star(x, y, r, 4, .28), ("#F0A020", "#FFE08A")), px=x, py=y).key("s", (at, 0), (at + 200, 1.2, "dq"), (at + 380, .8, "ad")))
    letters, t, b = word(fonts["bangers"], 112, 213)
    fill = linear(88, 0, 200, 0, (0, accent), (1, second))
    for i, l in enumerate(letters):
        at = 660 + 40 * i
        k.nodes.append(group(shape(l["d"], fill, fa=0).key("fa", (at, 0), (at + 80, 1, "dq")), px=l["cx"], py=b).key("ty", (at, -26), (at + 260, 0, "os"))
                       .key("sy", (at, 1.5), (at + 260, 1, "os")))
    return k


LOOKS = (vice, fire, water, earth, air, ronin, star_mage, kitsune, picture)


# ---------------------------------------------------------------------------------------------------------------------
# Writing


def write_node(look, node, indent, targets):
    pad = " " * indent
    if node.keys:
        name = f"n{look.count}"
        look.count += 1
        node.attrs = {"android:name": name, **node.attrs}
        animators = []
        for prop, v0, v1, start, dur, ease in node.keys:
            timing = f'android:startOffset="{start}" android:duration="{dur}" android:interpolator="{EASE[ease]}"'
            if prop == "route":
                animators.append(f'<objectAnimator android:propertyXName="translateX" android:propertyYName="translateY" android:pathData="{v0}" {timing} />')
            elif prop == "pathData":
                animators.append(f'<objectAnimator android:propertyName="pathData" android:valueType="pathType" android:valueFrom="{v0}" android:valueTo="{v1}" {timing} />')
            else:
                animators.append(f'<objectAnimator android:propertyName="{prop}" android:valueType="floatType" android:valueFrom="{fmt(v0)}" android:valueTo="{fmt(v1)}" {timing} />')
        body = "\n".join(f"                {a}" for a in animators)
        targets.append(f'    <target android:name="{name}">\n        <aapt:attr name="android:animation">\n            <set android:ordering="together">\n'
                       f'{body}\n            </set>\n        </aapt:attr>\n    </target>')
    attrs = {}
    for key, value in node.attrs.items():
        if key == "fill":
            attrs["android:fillColor"] = look.color(value)
        elif key == "stroke":
            attrs["android:strokeColor"] = look.color(value)
        else:
            attrs[key] = value
    for key in ("android:trimPathStart", "android:trimPathEnd"):
        if key in attrs and attrs["android:pathData"].count("M") != 1:
            sys.exit(f"{look.name}: a trimmed path has more than one contour: {attrs['android:pathData'][:60]}")
    head = f"{pad}<{node.kind} " + " ".join(f'{key}="{value}"' for key, value in attrs.items())
    if node.gradient:
        g = dict(node.gradient)
        stops = "".join(f'<item android:offset="{fmt(o)}" android:color="{look.color(c)}" />' for o, c in g.pop("stops"))
        at = " ".join(f'android:{key}="{value}"' for key, value in g.items())
        return (f'{head}>\n{pad}    <aapt:attr name="android:fillColor">\n{pad}        <gradient {at}>{stops}</gradient>\n'
                f"{pad}    </aapt:attr>\n{pad}</{node.kind}>")
    if node.children:
        inner = "\n".join(write_node(look, c, indent + 4, targets) for c in node.children)
        return f"{head}>\n{inner}\n{pad}</{node.kind}>"
    return head + " />"


HEADER = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by tools/splash/gen_theme_splash.py: edit that script, not this file. -->\n'


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--font", required=True, help="Roboto Black (roboto-latin-900-normal.woff or .ttf)")
    ap.add_argument("--res", default="app/src/main/res", help="the app's res directory")
    args = ap.parse_args()
    here = "app/src/main/res/font"
    fonts = {"roboto": args.font, "yellowtail": f"{here}/yellowtail.ttf", "bangers": f"{here}/bangers.ttf"}
    light, dark = [], []
    for make in LOOKS:
        look = make(fonts)
        targets = []
        body = "\n".join(write_node(look, n, 12, targets) for n in look.nodes)
        path = os.path.join(args.res, "drawable", f"splash_{look.name}.xml")
        with open(path, "w") as f:
            f.write(f"{HEADER}<!-- {look.name}: {look.about}. -->\n<animated-vector {base.NS}>\n"
                    f'    <aapt:attr name="android:drawable">\n        <vector {base.VECTOR_ATTRS}>\n{body}\n        </vector>\n    </aapt:attr>\n'
                    + "\n".join(targets) + "\n</animated-vector>\n")
        for key, (day, night) in look.colors.items():
            light.append(f'    <color name="{key}">{full(day)}</color>')
            dark.append(f'    <color name="{key}">{full(night)}</color>')
        print(f"{look.name}: {os.path.getsize(path) / 1024:.0f} KB, {len(targets)} moving parts, {len(look.colors)} colours")
    for folder, items in (("values", light), ("values-night", dark)):
        with open(os.path.join(args.res, folder, "colors_splash.xml"), "w") as f:
            f.write(HEADER + "<resources>\n" + "\n".join(items) + "\n</resources>\n")


if __name__ == "__main__":
    main()
