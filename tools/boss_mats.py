"""Procedural materials for boss_mesh: each returns rgb, or (rgb, glow, alpha)."""
import math
import numpy as np
from boss_mesh import hx, mix, sat, step, fbm, vnoise, worley


def edges(c, rgb, hi=.22, lo=.0, w=.45):  # worn bright rims with a dark line inside, only on box faces
    e = c.E + (fbm(c.P, .9, 5, 2) - .5) * .5
    return rgb * (1 + hi * (1 - step(0, w, e)) - lo * step(w * .6, w, e) * (1 - step(w, w * 2.2, e)))[..., None]
def rings_at(c, w=.3):  # 0..1 on the profile corners of a lathe / torus
    r = np.zeros(c.V.shape)
    for y in c.o.get("rings", [])[1:-1]: r = np.maximum(r, 1 - step(0, w, np.abs(c.v * c.H - y)))
    return r


def stone(a="#8d877b", b="#5f5a52", moss="#66803c", mossy=.35, courses=0, crack=1.):
    a, b, moss = hx(a), hx(b), hx(moss)
    def f(c):
        n = fbm(c.P, .22, 1); g = fbm(c.P, 1.4, 4, 3); rgb = mix(b, a, step(.25, .75, n * .7 + g * .3)) * (1 + (vnoise(c.P, 3.7, 9) - .5) * .22)[..., None]
        d1, d2, _ = worley(c.P + fbm(c.P, .5, 2, 2)[..., None] * 2.5, .17, 3); k = (1 - step(.0, .045, d2 - d1)) * step(.42, .6, fbm(c.P, .13, 11, 2)) * crack
        rgb = rgb * (1 - .62 * k)[..., None] + (.10 * np.roll(k, 1, 0) * (1 - k))[..., None]
        if courses:  # masonry
            y = c.P[..., 1] / courses; row = np.floor(y); x = (c.U / (courses * 1.9)) + (row % 2) * .5; j = np.minimum(np.minimum(y - row, 1 - (y - row)) * courses, np.minimum(x - np.floor(x), 1 - (x - np.floor(x))) * courses * 1.9)
            rgb = rgb * (1 + (np.sin(row * 12.9 + np.floor(x) * 78.2) * .5) * .16)[..., None] * (.52 + .48 * step(.05, .32, j))[..., None]
        m = step(1 - mossy, 1.12 - mossy * .5, fbm(c.P, .16, 21, 4) * .75 + .42 * sat(-c.N[..., 1]) + .12 * step(18, 24, c.P[..., 1]))
        rgb = mix(rgb, moss * (.55 + .8 * vnoise(c.P, 2.6, 31))[..., None], m * .9)
        return edges(c, rgb, .25, .12)
    return f


def bronze(a="#a87838", b="#5a3a1c", pat="#4f9a86", band=None, patina=.5, engrave=None):
    a, b, pat = hx(a), hx(b), hx(pat)
    def f(c):
        n = fbm(c.P, .3, 2); rgb = mix(b, a, step(.2, .8, n * .6 + .4 * fbm(c.P * np.array([1, .25, 1]), 1.8, 6, 2)))
        rgb = rgb * (1 + .35 * sat(np.sin(c.V * .55 + 1.1)) ** 4)[..., None]; r = rings_at(c, .35)
        if engrave:
            q = engrave(c); hi = np.roll(q, 1, 0) * (1 - q); rgb = rgb * (1 - .5 * q)[..., None] + (hi * .22)[..., None] * a
        p = step(1 - patina, 1.25 - patina, fbm(c.P, .24, 33, 4) + .28 * r + .22 * (1 - sat(c.ao if hasattr(c, "ao") else 1))); rgb = mix(rgb, pat * (.7 + .5 * vnoise(c.P, 1.9, 3))[..., None], p * .78)
        rgb = rgb * (1 + .45 * r * (1 - p))[..., None]
        return edges(c, rgb, .5, .1)
    return f


def wood(a="#7a4a2c", b="#3f2415", axis=0, wear=.3, paint=None):
    a, b = hx(a), hx(b); paint = hx(paint) if paint else None
    def f(c):
        s = np.ones(3) * 1.; s[axis] = .09; w = fbm(c.P, .35, 5, 2)[..., None] * 1.4; g = fbm((c.P + w) * s, 1.7, 7, 3); l = .5 + .5 * np.sin((g * 9 + fbm(c.P * s, .5, 8, 2) * 8) * 2.2)
        rgb = mix(b, a, sat(.25 + .55 * g + .3 * l)); d1, _, _ = worley(c.P * s, .33, 12); rgb = rgb * (1 - .5 * (1 - step(.02, .1, d1)))[..., None]
        if paint is not None: rgb = mix(paint * (.72 + .5 * g)[..., None], rgb, step(.56, .66, fbm(c.P, .5, 41, 4) + .3 * (1 - step(0, .9, c.E))))
        if abs(c.N[..., axis]).mean() > .8:  # end grain
            r = np.hypot(c.u - .5, c.v - .5) * max(c.W, c.H); rgb = mix(b, a, .35 + .4 * (.5 + .5 * np.sin(r * 5 + fbm(c.P, .8, 3, 2) * 4)))
        return edges(c, rgb, .35 * wear / .3, .15)
    return f


def tiles(a="#3d5f6e", b="#1f333f", w=3.0, h=3.2, moss="#5f7a3c", mossy=.3):  # overlapping round-ended roof tiles
    a, b, moss = hx(a), hx(b), hx(moss)
    def f(c):
        row = np.floor(c.V / h); y = c.V / h - row; x = c.U / w + (row % 2) * .5; col = np.floor(x); x = x - col; arc = 1 - np.sqrt(sat(1 - (2 * x - 1) ** 2)) * .42
        lip = step(-.06, .06, y - (1 - arc * .42 + .0)); shade = .62 + .55 * np.sin(np.pi * x) ** .7; r = np.sin(row * 127.1 + col * 311.7) * 43758.5; r = r - np.floor(r)
        rgb = mix(b, a, sat(.35 + .5 * r + .3 * (fbm(c.P, .9, 3, 3) - .5))) * shade[..., None] * (1.18 - .75 * lip)[..., None] * (1 - .35 * step(.18, .0, y))[..., None]
        m = step(1 - mossy, 1.1 - mossy * .5, fbm(c.P, .2, 51, 4) + .3 * lip); return mix(rgb, moss * (.5 + .8 * vnoise(c.P, 2.4, 6))[..., None], m * .85)
    return f


def plain(col, var=.18, f0=.5, glow=0., hi=.25):
    col = hx(col)
    def f(c):
        rgb = col * (1 + (fbm(c.P, f0, 3, 3) - .5) * 2 * var + (vnoise(c.P, 3.1, 4) - .5) * var * .5)[..., None]; rgb = edges(c, rgb, hi, .08)
        return (rgb, rgb * glow, None) if glow else rgb
    return f


def ember(core="#ffd27a", mid="#ff7a22", dark="#5a1608", f0=.45, k=1.):  # molten / ghost light, bright in the noise ridges
    core, mid, dark = hx(core), hx(mid), hx(dark)
    def f(c):
        n = 1 - np.abs(fbm(c.P, f0, 13, 3) * 2 - 1); n = step(.35, 1, n); rgb = mix(mix(dark, mid, sat(n * 2)), core, sat(n * 2 - 1)); return rgb, rgb * k * (.35 + .65 * n)[..., None], None
    return f


def rope(a="#d8c69a", b="#8a7348", tw=2.4):
    a, b = hx(a), hx(b)
    def f(c):
        k = c.u * 2 + c.V / tw; s = np.sin(np.pi * (k - np.floor(k))); return mix(b, a, s ** .8) * (.82 + .36 * vnoise(np.stack([c.U * 2.2 + c.V, c.V * .5, c.V * 0], -1), 2.2, 4))[..., None]
    return f


def cloth(a, b, pat=None, hem=None, scale=4., fray=0., glow=0.):
    """woven cloth; pat(U, V) in 0..1 is printed in colour b, hem = colour of the border at the lower edge."""
    a, b = hx(a), hx(b); hem = hx(hem) if hem else None
    def f(c):
        w = .5 + .25 * np.sin(c.U * 12.6) + .25 * np.sin(c.V * 12.6 + np.floor(c.U * 2) * np.pi); fold = fbm(np.stack([c.U * .45, c.V * .07, c.U * 0 + c.seed], -1), .9, 17, 3); p = pat(c.U / scale, c.V / scale) if pat else 0 * c.U
        rgb = mix(a, b, p) * (.72 + .22 * w + .38 * (fold - .5) * 2 * .6)[..., None]
        if hem is not None:
            d = c.H - (c.v * c.H); h = 1 - step(1.5, 1.7, d); rgb = mix(rgb, hem * (.75 + .35 * w)[..., None], h); rgb = rgb * (1 - .45 * (step(1.55, 1.7, d) * (1 - step(1.8, 2.0, d))))[..., None]
        al = None
        if fray: al = (c.H - c.v * c.H > fray * vnoise(np.stack([c.U, c.U * 0, c.U * 0 + c.seed], -1), 1.6, 3)).astype(float)
        return rgb, (rgb * (p * glow)[..., None] if glow else None), al
    return f


# ---- traditional geometric patterns, tiling with period 1
def seigaiha(u, v):  # concentric waves
    o = np.zeros(np.shape(u))
    for k in (1, 0):
        row = np.floor(v * 2) + k; x = u + (row % 2) * .5; x = x - np.floor(x) - .5; y = v * 2 - row + 0.; r = np.hypot(x, y * .5) * 2; m = (r < 1) & (y < 1.); o = np.where(m, ((r * 3.5) % 1 < .5).astype(float), o) if k else np.where((r < 1), ((r * 3.5) % 1 < .5).astype(float), o)
    return o
def asanoha(u, v):  # hemp leaf: lines of a triangular lattice plus their medians
    x, y = u * 2, v * 2 / math.sqrt(3) * 1.732 / 1.; d = np.full(np.shape(u), 9.)
    for a in (0, 60, 120, 30, 90, 150):
        t = math.radians(a); q = x * math.cos(t) + y * math.sin(t); q = q * (1 if a % 60 else 1.1547); d = np.minimum(d, np.abs(q - np.round(q)))
    return 1 - step(.03, .08, d)
def checks(u, v): return ((np.floor(u * 2) + np.floor(v * 2)) % 2).astype(float)
def yagasuri(u, v):  # arrow feathers
    x = u * 2; k = np.floor(x); f = np.abs(x - k - .5); y = v + (k % 2) * .5 + f * .55; return ((y - np.floor(y)) < .5).astype(float)
def dots(u, v):
    x, y = u * 2 - np.floor(u * 2) - .5, v * 2 - np.floor(v * 2) - .5; return 1 - step(.2, .27, np.hypot(x, y))
def stripes(u, v): return ((u * 2) % 1 < .35).astype(float)


def glowing(col, k=1.):
    col = hx(col); return lambda c: (np.ones(c.U.shape + (1,)) * col, np.ones(c.U.shape + (1,)) * col * k, None)


def shell(a="#4d6c7c", b="#243742", spot="#d8c49a", under="#e6d3ae", y=(6, 15), tip=None):  # crab armour: mottled, bumpy, paler underneath
    a, b, spot, under = hx(a), hx(b), hx(spot), hx(under)
    def f(c):
        n = fbm(c.P, .3, 2); rgb = mix(b, a, step(.25, .75, n)); d1, d2, i = worley(c.P, .55, 9); rgb = mix(rgb, spot, (1 - step(.16, .3, d1)) * (i > .55) * .75); d3, _, _ = worley(c.P, 1.5, 4); rgb = rgb * (1.16 - .42 * step(.1, .55, d3))[..., None]
        rgb = mix(rgb, under * (.8 + .3 * n)[..., None], step(y[0], y[1], c.P[..., 1] + (n - .5) * 5) * (.35 + .65 * step(-.2, .7, c.N[..., 1])))
        if tip: d = step(tip[0], tip[1], c.v + (vnoise(c.P, 1.2, 8) - .5) * .12); rgb = mix(rgb, hx(tip[2]) * (.7 + .6 * n)[..., None], d)
        return edges(c, rgb * (1 + .3 * sat(-c.N[..., 1]) ** 3)[..., None], .2, .1)
    return f


def brick(a="#b3633c", b="#6e3420", h=1.7, w=3.4, soot=(-20, -8), crack=1.):  # kiln bricks; the mortar glows where the wall has cracked
    a, b = hx(a), hx(b); mort = hx("#8f8170"); core, mid = hx("#ffe09a"), hx("#ff7418")
    def f(c):
        y = c.V / h; r = np.floor(y); n = max(1, round(c.W / w)); x = c.u * n + (r % 2) * .5; k = np.floor(x); g = np.sin(r * 91.7 + (k % n) * 47.3) * 4375.5; g = g - np.floor(g)
        j = np.minimum(np.minimum(y - r, 1 - y + r) * h, np.minimum(x - k, 1 - x + k) * w); m = 1 - step(.1, .24, j + (vnoise(c.P, 3, 2) - .5) * .12)
        rgb = mix(b, a, sat(.15 + .75 * g + .5 * (fbm(c.P, .8, 3, 3) - .5))) * (1 + .3 * (vnoise(c.P, 3.6, 6) - .5))[..., None] * (1 + .25 * (1 - step(.24, .5, j)))[..., None]; rgb = mix(rgb, mort * .75, m)
        s_ = 1 - step(soot[0], soot[1], c.P[..., 1] + (fbm(c.P, .3, 8, 3) - .5) * 8); rgb = rgb * (1 - .72 * s_)[..., None]
        d1, d2, _ = worley(c.P + fbm(c.P, .6, 2, 2)[..., None] * 2, .16, 15); e = d2 - d1; z = step(.5, .62, fbm(c.P, .11, 27, 2)) * crack; q = (1 - step(.02, .06, e)) * z; w2 = (1 - step(.04, .22, e)) * z
        rgb = mix(rgb, mid * .8, w2 * .5); rgb = mix(rgb, core, q); return edges(c, rgb, .1, .1), mix(mid, core, q) * (q + w2 * .35)[..., None], None
    return f


def glaze(a, b, drip="#efe6d0", at=.35):  # thrown pottery: throwing rings, a run of glaze, fine crackle
    a, b, drip = hx(a), hx(b), hx(drip)
    def f(c):
        n = fbm(c.P, .5, 3); rgb = mix(b, a, step(.2, .8, n * .6 + .4 * c.v)) * (1 + .1 * np.sin(c.V * 5))[..., None]; l = at + .22 * (vnoise(np.stack([c.u * 9, c.u * 0, c.u * 0 + c.seed], -1), 1, 4) - .3); m = 1 - step(l, l + .03, c.v); rgb = mix(rgb, drip * (.9 + .15 * n)[..., None], m)
        d1, d2, _ = worley(c.P, 1.4, 5); rgb = rgb * (1 - .16 * (1 - step(.02, .07, d2 - d1)))[..., None]; return rgb * (1 + .45 * np.exp(-((c.u - .2) / .05) ** 2) * (np.abs(c.v - .4) < .28))[..., None]
    return f


def eyeball(iris="#ffb02e", dark="#1a0d06", slit=(.10, .55), k=1., at=.5):  # lathe mapping: looks along -z when the seam sits at the back
    iris, dark = hx(iris), hx(dark)
    def f(c):
        x, y = (c.u - at) * 2 * math.pi, (c.v - .5) * math.pi; r = np.hypot(x, y); rgb = mix(iris * 1.15, iris * .45, step(.2, 1.0, r)); rgb = mix(rgb, dark, step(.95, 1.05, r)); g = mix(iris, iris * 0, step(.6, 1.0, r)); p = np.hypot(x / slit[0], y / slit[1]); q = 1 - step(.85, 1.1, p)
        rgb = mix(rgb, dark * .3, q); g = mix(g, g * 0, q); h = 1 - step(.12, .2, np.hypot(x + .3, y + .35)); return mix(rgb, np.ones(3), h), mix(g * k, np.ones(3), h), None
    return f


def porcelain(face=True, col="#f3ece0", crack=.6):
    col = hx(col)
    def f(c):
        rgb = col * (.96 + .08 * fbm(c.P, .5, 3, 3))[..., None]; g = np.zeros(c.U.shape + (3,)); d1, d2, _ = worley(c.P + fbm(c.P, .8, 6, 2)[..., None], .27, 7); k = (1 - step(.0, .035, d2 - d1)) * step(.55, .62, fbm(c.P, .3, 19, 2)) * crack; rgb = rgb * (1 - .7 * k)[..., None]
        if face:  # painted face: slanted glowing eyes, high brows, small mouth, marks on the forehead and cheeks
            x, y = (c.u - .5) * 2 * math.pi, (c.v - .5) * math.pi; ax = np.abs(x); teal = hx("#6ff5da"); red = hx("#c2283a"); ink = hx("#241a22")
            ey = -.02 - .32 * (ax - .42); e = np.hypot((ax - .43) / .25, (y - ey) / .085); rgb = mix(rgb, red, (1 - step(1.0, 1.9, e)) * step(.3, .5, ax) * .75); rgb = mix(rgb, ink, 1 - step(1.1, 1.35, e)); m = 1 - step(.75, 1., e); rgb = mix(rgb, teal, m); g = g + m[..., None] * teal
            b = np.hypot((ax - .36) / .13, (y + .52) / .06); rgb = mix(rgb, ink, (1 - step(.6, 1.2, b)) * .8); mo = np.hypot(x / .15, (y - .62 - .25 * ax) / .062); rgb = mix(rgb, red, 1 - step(.85, 1.1, mo)); rgb = mix(rgb, ink, (1 - step(.0, .016, np.abs(y - .62))) * (ax < .14))
            d = np.hypot(x / .06, (y + .82) / .11); rgb = mix(rgb, red, 1 - step(.85, 1.1, d)); n = (1 - step(.02, .05, np.abs(ax - .05 - .03 * step(.1, .35, y)))) * step(-.05, .3, y) * (y < .36); rgb = rgb * (1 - .22 * n)[..., None]
        return rgb, g, None
    return f


def hair(a="#2b2433", b="#0e0b14", shine="#6d6a9a"):
    a, b, shine = hx(a), hx(b), hx(shine)
    def f(c):
        s_ = fbm(np.stack([c.U * 2.2, c.V * .06, c.U * 0 + c.seed], -1), 1.2, 5, 3); rgb = mix(b, a, s_); rgb = mix(rgb, shine, sat(s_ * 1.6 - .5) * (np.exp(-((c.v - .22) / .08) ** 2) + .5 * np.exp(-((c.v - .62) / .1) ** 2)) * .8)
        return rgb, None, (c.v < .62 + .55 * vnoise(np.stack([c.U, c.U * 0, c.U * 0 + c.seed], -1), 1.7, 9)).astype(float)
    return f


def starglobe(a="#27337e", b="#0c1038"):  # night-sky lacquer with inlaid constellations and a gold graticule
    a, b = hx(a), hx(b); gold = hx("#e2b858"); st = hx("#dff2ff")
    def f(c):
        rgb = mix(b, a, fbm(c.P, .22, 4, 4)); neb = step(.55, .8, fbm(c.P, .16, 31, 4)); rgb = mix(rgb, hx("#6a4aa8"), neb * .55); d1, d2, i = worley(c.P, .42, 5); s_ = (1 - step(.07, .14, d1 / (.5 + i))) * (i > .35); d3, _, j = worley(c.P, 1.3, 6); t = (1 - step(.08, .16, d3)) * (j > .6) * .6
        q = (1 - step(.0, .03, np.abs((c.u * 6) % 1 - .5))) + (1 - step(.0, .035, np.abs((c.v * 5) % 1 - .5))); q = sat(q); rgb = mix(rgb, gold, q * .9); m = np.maximum(s_, t) * (1 - q); rgb = mix(rgb, st, m); return rgb, st * m[..., None] + hx("#7a5ad8") * (neb * .16)[..., None], None
    return f


def brass(a="#c79a48", b="#6a4a1e", ticks=0, runes=None, patina=.18, band=None):
    run = hx(runes) if runes else None; m0 = bronze(a, b, patina=patina)
    def f(c):
        rgb = m0(c); g = np.zeros(c.U.shape + (3,))
        if ticks:  # graduated scale on the broad faces
            q = c.U / c.W * ticks; d = np.abs(q - np.round(q)) * c.W / ticks; big = np.round(q) % 5 == 0; y = (c.V * 2 / (band or max(.5, c.H))) % 2; t = (1 - step(.08, .17, d)) * (y > np.where(big, .7, 1.2)) * (y < 1.85); rgb = rgb * (1 - .6 * t)[..., None]
            if run is not None: z = (1 - step(.12, .3, d)) * big * (y > .3) * (y < .62); rgb = mix(rgb, run, z); g = g + run * z[..., None]
        return rgb, g, None
    return f


def crystal(a="#eaffff", b="#58b8ff", d="#2a2fa8", k=1.):
    a, b, d = hx(a), hx(b), hx(d)
    def f(c):
        d1, d2, i = worley(c.P, .3, 8); n = 1 - np.abs(fbm(c.P, .5, 3, 3) * 2 - 1); rgb = mix(d, b, sat(.25 + .7 * i)); rgb = mix(rgb, a, sat((1 - step(.02, .12, d2 - d1)) * .8 + step(.75, 1, n))); return rgb, rgb * k * .9, None
    return f


def washi(col, pat=None, ink="#b8402c", scale=5., gold=.0, hem=None, crease=1.):
    """folded paper: fibres, printed pattern, and a crease that splits the face into a lit and a shaded half."""
    col, ink = hx(col), hx(ink); hem = hx(hem) if hem else None
    def f(c):
        fb = step(.70, .84, fbm(np.stack([c.U * .5, c.V * 2.6, c.U * 0 + c.seed], -1), 1.1, 3, 2)); rgb = col * (.93 + .11 * fbm(c.P, .6, 4, 3))[..., None] * (1 - .10 * fb)[..., None]
        if pat: rgb = mix(rgb, ink, pat(c.U / scale, c.V / scale) * .9)
        if gold: d1, _, i = worley(np.stack([c.U, c.V, c.U * 0 + c.seed], -1), .8, 9); rgb = mix(rgb, hx("#d9ad48"), (1 - step(.2, .24, d1)) * (i < gold))
        if hem is not None: rgb = mix(rgb, hem, 1 - step(.9, 1.05, (1 - c.v) * c.H))
        d = c.u + c.v * .35 - .62; rgb = rgb * (1 - .10 * crease * (d > 0) - .20 * crease * (1 - step(0, .02, np.abs(d))))[..., None]; e = c.E if c.E.min() < 8 else np.minimum(c.v, 1 - c.v) * c.H; return rgb * (1 + .16 * (1 - step(0, .3, e)))[..., None]
    return f


def manta(top=True):
    a, b, pale, cy = hx("#2d4f73"), hx("#101f36"), hx("#d9e6e6"), hx("#7fe6ff")
    def f(c):
        n = fbm(c.P, .16, 3, 4); x = np.abs(c.P[..., 0]); g = np.zeros(c.U.shape + (3,))
        if not top:
            rgb = pale * (.82 + .25 * n)[..., None]; rgb = mix(rgb, a, step(17, 31, x + n * 6)); z = c.P[..., 2]
            for i in range(5): rgb = rgb * (1 - .55 * (1 - step(.15, .35, np.abs(z - (-3 + i * 1.7) + .12 * (x - 4) ** 2 * .3))) * (x > 2.4) * (x < 5.6))[..., None]
            return rgb
        rgb = mix(b, a, step(.2, .85, n + .012 * x)); d1, _, i = worley(c.P * np.array([1, 0, 1]), .34, 6); s_ = (1 - step(.10 + .12 * i, .16 + .12 * i, d1)) * (i > .3); rgb = mix(rgb, pale, s_ * .95); g = g + cy * (s_ * (i > .72))[..., None] * .8
        w = np.sin(x * .42 - .5 * np.abs(c.P[..., 2] * .35 + n * 3)); l = (1 - step(.0, .10, np.abs(w))) * step(9, 15, x); rgb = mix(rgb, cy * .8, l * .8); g = g + cy * (l * .75)[..., None]; return rgb, g, None
    return f
