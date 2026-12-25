#!/usr/bin/env python3
"""Builds the original bosses: python3 tools/gen_bosses.py [id ...] [--preview DIR]"""
import math, os, sys, tempfile
from multiprocessing import Pool
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from boss_mesh import *
from boss_mats import *

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/hyrulecreatures")
cos, sin, pi = math.cos, math.sin, math.pi


# ================================================================ Kanemori, the walking belfry
def bell_warden():
    s = Boss("bell_warden", (256, 300)); st = stone(courses=0, mossy=.38); st2 = stone("#7c766b", "#4d4942", mossy=.5); br = bronze(); wd = wood("#8a3a28", "#3a1812", 0, paint="#a8402c"); wz = wood("#8a3a28", "#3a1812", 2, paint="#a8402c"); wy = wood("#8a3a28", "#3a1812", 1, paint="#a8402c")
    B = s.bone; B("hull", "root", 0, 1, 0)
    # frame: a square of vermilion beams with stepped brackets
    for z in (-8.6, 8.6): s.box("hull", (0, 1, z), (23, 2.4, 2.4), wd, bev=.35); s.box("hull", (0, -11.2, z), (22, 2, 2.2), wd, bev=.3)
    for x in (-8.6, 8.6): s.box("hull", (x, .6, 0), (2.4, 2.4, 22), wz, bev=.35); s.box("hull", (x, -11.6, 0), (2.2, 2, 21), wz, bev=.3)
    for x in (-8.6, 8.6):
        for z in (-8.6, 8.6):
            s.box("hull", (x, -5, z), (2.6, 11, 2.6), wy, bev=.35); s.lathe("hull", [(1.9, -.9), (2.1, -.3), (2.1, .3), (1.9, .9)], 8, br, at=(x, 2.2, z), key="cuff"); s.box("hull", (x, -13.2, z), (3.6, 1.2, 3.6), wd, bev=.25, bt=(.7, .7), key="br1"); s.box("hull", (x, -14.3, z), (5, 1, 5), wd, bev=.25, bt=(.75, .75), key="br2")
    for a in range(4):  # railing
        r = rotm(0, a * 90, 0)
        for x in (-5.4, -2.7, 0, 2.7, 5.4):
            if a == 0 and abs(x) < 4: continue
            p = r @ np.array([x, -1.4, -8.8]); s.box("hull", p, (.8, 3, .8), wy, rot=(0, a * 90, 0), key="bal")
        p = r @ np.array([0, -3.1, -8.8]); s.box("hull", p, (15, .9, 1.1), wd, rot=(0, a * 90, 0), key="rail", bev=.2) if a else None
    # hip roof, two tiers of curved tiled slopes with upturned corners
    rt = tiles()
    def roof(y0, y1, r0, r1, sag, up, bone="roof"):
        for a in range(4):
            R = rotm(0, a * 90, 0)
            def f(u, v, R=R):
                u, v = np.broadcast_arrays(np.asarray(u, float), np.asarray(v, float)); w = r0 + (r1 - r0) * v; x = (u * 2 - 1); y = y0 + (y1 - y0) * (1 - (1 - v) ** sag) - up * (np.abs(x) ** 3) * v ** 2; return np.stack([x * w, y, -w * np.ones_like(x)], -1) @ R.T
            s.sheet(bone, f, 8, 5, 2 * r1, math.hypot(r1 - r0, y1 - y0) * 1.08, rt, ref=(0, 40, 0), smooth="uv")
            def g(u, v, R=R): # underside / eave board
                p = f(u, np.asarray(v) * .0 + 1.); q = np.array(p); q[..., 1] += np.asarray(v) * 1.1; return q
            s.sheet(bone, g, 8, 1, 2 * r1, 1.1, plain("#c9a24a", .2), ref=(0, y1, 0), smooth="", key=("eave", r1))
            def h(u, v, R=R): p = f(u, 1 - np.asarray(v) * .55); q = np.array(p); q[..., 1] += 1.1 - np.asarray(v) * .2; return q
            s.sheet(bone, h, 8, 1, 2 * r1, 5, wood("#6a3020", "#2a120c", 2), ref=(0, y0 - 30, 0), smooth="", key=("soffit", r1))
            pts = [np.array(f(np.array(1.), np.array(v))) + np.array([0, -.3, 0]) for v in np.linspace(0, 1, 6)]  # hip ridges end in a curl
            d = pts[-1] - pts[-2]; pts += [pts[-1] + d * .35 + np.array([0, -.9, 0]), pts[-1] + d * .45 + np.array([0, -2.2, 0])]
            s.tube(bone, pts, [.8, .8, .85, .9, .95, 1, .85, .3], plain("#2a424f", .3), n=6, key=("ridge", r1))
    B("roof", "hull", 0, -14, 0); B("roof2", "roof", 0, -20, 0)
    roof(-22.5, -14.6, 5.2, 15.5, 1.7, 2.2); s.box("roof2", (0, -23.4, 0), (8.6, 3.4, 8.6), wood("#d8c9a6", "#8f7d5c", 1), bev=.3)
    for z in (-4.4, 4.4): s.box("roof2", (0, -23.4, z), (1, 3.2, .5), wy)
    roof(-32.5, -24.8, 1.2, 9.2, 1.9, 1.8, "roof2")
    s.lathe("roof2", [(.4, -7.5), (1.5, -6), (1.9, -4.8), (1.4, -3.4), (.7, -3), (1.6, -2.4), (.7, -1.8), (2, -1), (2.4, 0)], 10, bronze(patina=.3), at=(0, -31.8, 0))
    # the bell: rim, bands, bosses, crown loop, and a ghost light burning inside it
    B("bell", "hull", 0, -11, 0)
    def eng(c):
        q = np.zeros(c.U.shape)
        for y in (3.2, 4.0, 9.2, 10.0): q = np.maximum(q, 1 - step(.1, .22, np.abs(c.V - y)))
        k = c.U / c.W * 8; k = np.abs(k - np.round(k)) * c.W / 8; q = np.maximum(q, (1 - step(.15, .28, np.abs(k - .7))) * (c.V > 4) * (c.V < 9.2)); w = ((c.V - 11.6) / 1.6); return np.maximum(q, (np.abs(w) < .5) * (np.abs(((c.U / 1.6) % 1) - .5) + np.abs(w) < .36))
    s.lathe("bell", [(.1, 0), (3.4, .2), (5.2, 1.2), (6, 3), (6.3, 6), (6.6, 9), (7.1, 11.4), (7.9, 13), (8.1, 14), (7.2, 14.2), (6.4, 13), (5.6, 9), (5, 3), (0.1, 1.6)], 20, bronze(engrave=eng, patina=.42), at=(0, -9.6, 0), axisref=True)
    for a in range(16):
        for j, y in enumerate((-4.6, -2.9)):
            t = 2 * pi * (a + .5) / 16
            if a % 4 in (1, 2): s.lathe("bell", [(.05, -.75), (.4, -.55), (.6, 0)], 6, bronze(patina=.15), at=(sin(t) * 6.35, y, -cos(t) * 6.35), rot=(90 * cos(t), 0, 90 * sin(t)), key="nub")
    s.torus("bell", (0, -10.4, 0), 1.5, [(.5, 0), (0, .5), (-.5, 0), (0, -.5)], 10, bronze(patina=.3), rot=(90, 0, 0))
    s.ball("bell", (0, -4.2, 0), 4.4, ember("#eafff4", "#4fe0b8", "#0c4a44", k=1.), 10, 6, ao=False)
    B("clapper", "bell", 0, -4, 0); s.tube("clapper", [(0, -4, 0), (0, 1, 0), (0, 5.4, 0)], [.45, .5, .6], bronze(patina=.2), n=6); s.ball("clapper", (0, 7.4, 0), 2.5, ember("#f2fff8", "#6ff0cc", "#1c6a5c", k=1.1), 10, 6, ao=False); s.torus("clapper", (0, 7.4, 0), 2.45, [(.35, -.5), (.35, .5), (-.2, .5), (-.2, -.5)], 12, br)
    # striker log on ropes behind the bell
    B("ropeS", "hull", 0, -11, 9); B("striker", "ropeS", 0, 1.8, 13); s.tube("ropeS", [(-1.6, -11, 10), (-1.2, -4, 12), (-1, 1, 13.5)], .28, rope(), n=5, key="srope"); s.tube("ropeS", [(1.6, -11, 10), (1.2, -4, 12), (1, 1, 13.5)], .28, rope(), n=5, key="srope")
    s.lathe("striker", [(.1, -7.2), (1.5, -7), (1.9, -6.2), (1.7, -5), (1.7, 7.4), (1.9, 8), (.1, 8.2)], 10, wood("#9a7446", "#4a321c", 2), at=(0, 1.8, 16.5), rot=(90, 0, 0))
    for z in (11.4, 20.6): s.lathe("striker", [(1.95, -.6), (2.1, 0), (1.95, .6)], 10, br, at=(0, 1.8, z), rot=(90, 0, 0), key="sband")
    # guardian face hanging in the front: a carved stone mask with rope beard
    B("head", "hull", 0, -3, -10); ms = stone("#a39c8e", "#6b655b", mossy=.28)
    s.box("head", (0, -4, -10.8), (10, 9.5, 3.2), ms, bev=.9, bt=(.78, .9)); s.box("head", (0, -7.2, -12.6), (10.6, 2, 2.4), ms, bev=.5, rot=(-8, 0, 0)); s.box("head", (0, -3, -13), (2, 4.6, 2.2), ms, bev=.5, t=(.6, .5)); s.box("head", (0, 1.4, -11.8), (5.4, 2.6, 2.6), ms, bev=.6, bt=(.6, .8))
    for x in (-1, 1):
        s.box("head", (x * 2.9, -7.6, -13.2), (4.6, 1.5, 1.6), ms, bev=.35, rot=(0, 0, x * 14)); s.box("head", (x * 2.9, -4.8, -12.35), (2.8, 1.3, .7), glowing("#9dffe4"), rot=(0, 0, x * 10), ao=False); s.box("head", (x * 3.9, -1.6, -12.2), (2.6, 3, 1.6), ms, bev=.5, rot=(0, 0, x * 12))
        s.tube("head", [(x * 4.6, -8.6, -11), (x * 6.4, -11, -11.4), (x * 6.6, -13.6, -12.4)], [1.1, .8, .1], stone("#c8bfa8", "#8a8270", mossy=.1), n=6)
    B("jaw", "head", 0, .4, -11); s.box("jaw", (0, 1.9, -12.5), (6.4, 1.6, 2.4), ms, bev=.4)
    for x in (-2, 0, 2): s.box("jaw", (x, .9, -13.3), (1, 1, .7), stone("#d8d0bc", "#a89f8a", mossy=0), bt=(1, 1), t=(.5, 1), key="tooth")
    # twisted rope with folded paper streamers across the front
    s.tube("hull", [(-10.4, -10.4, -9.8), (-6.5, -9.2, -10.8), (-3, -9.6, -11), (3, -9.6, -11), (6.5, -9.2, -10.8), (10.4, -10.4, -9.8)], [.7, 1, 1.1, 1.1, 1, .7], rope(), n=8)
    for i, x in enumerate((-8, 8)):
        n = f"shide{i}"; B(n, "hull", x, -9, -10.6)
        for k in range(3): s.box(n, (x + (k % 2 - .5) * 1.1, -8 + k * 2.2, -10.8), (1.6, 2.4, .15), plain("#f4f0e4", .06), rot=(0, 0, (k % 2 * 2 - 1) * 14), key="shide", only=("front", "back"))
    # corner lanterns
    for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        n = f"lamp{i}"; X, Z = x * 14.2, z * 14.2; B(n, "roof", X, -15.6, Z); s.tube(n, [(X, -15.6, Z), (X, -13, Z)], .2, rope(), n=4, key="lrope")
        s.lathe(n, [(.6, -2.6), (1.7, -2.4), (1.9, -1.9), (1.3, -1.9)], 8, bronze(patina=.3), at=(X, -10.6, Z), key="ltop"); s.lathe(n, [(1.4, -1.9), (2, -.9), (2, .7), (1.4, 1.7)], 8, lantern_paper("#ffcf86", "#e8722c"), at=(X, -10.6, Z), key="lpaper", ao=False); s.lathe(n, [(1.4, 1.6), (1.5, 2.1), (.4, 2.5)], 8, bronze(patina=.3), at=(X, -10.6, Z), key="lbot"); s.tube(n, [(X, -8.2, Z), (X, -6, Z)], [.35, .1], plain("#b8322a"), n=4, key="tassel")
    # hanging ivy
    for i, (x, z, l) in enumerate(((-11, 11, 7), (6, 13.6, 5), (13, 3, 6), (-13.4, -4, 5))):
        n = f"ivy{i}"; B(n, "roof", x, -14, z)
        for k in range(3): s.sheet(n, (lambda u, v, k=k: np.stack([x + (np.asarray(u) - .5) * 2.6 * cos(k * 1.05), -14.4 + np.asarray(v) * l, z + (np.asarray(u) - .5) * 2.6 * sin(k * 1.05)], -1)), 1, 2, 2.6, l, leaves(), key=("ivy", l), ao=False)
    # legs: shoulder, thigh pillar, bronze knee, shin pillar, splayed stone foot
    pil = stone(courses=2.6, mossy=.42)
    for n, sx, sz in (("FR", -1, -1), ("FL", 1, -1), ("BR", -1, 1), ("BL", 1, 1)):
        hx_, hz = sx * 9.6, sz * 9.6; kx, kz = sx * 14.6, sz * 14; fx, fz = sx * 14, sz * 13; B("thigh" + n, "hull", hx_, 1.5, hz); B("shin" + n, "thigh" + n, kx, 9, kz); B("foot" + n, "shin" + n, fx, 20.5, fz)
        s.ball("thigh" + n, (hx_, 1.5, hz), 3.4, st, 8, 5, key="hip" + n); s.tube("thigh" + n, [(hx_, 1.5, hz), (kx, 9, kz)], [2.5, 2.2], pil, n=8, key="th" + n); s.torus("thigh" + n, ((hx_ + kx) / 2, 5.2, (hz + kz) / 2), 2.4, [(.5, -.7), (.5, .7), (-.2, .7), (-.2, -.7)], 8, br, rot=(sz * 30, 0, -sx * 33), key="cuff2")
        s.ball("shin" + n, (kx, 9, kz), 2.9, bronze(patina=.35), 8, 5, key="knee"); s.tube("shin" + n, [(kx, 9, kz), (kx - sx * .1, 14, kz - sz * .2), (fx, 20.5, fz)], [2.3, 2.7, 3.0], pil, n=8, key="sh" + n); s.lathe("shin" + n, [(3.0, -.8), (3.3, 0), (3.0, .8)], 8, br, at=(kx - sx * .1, 13.6, kz - sz * .2), key="band3")
        s.box("foot" + n, (fx, 22, fz), (8, 4, 8), st2, bev=1., t=(.72, .72))
        s.leg("thigh" + n, "shin" + n, (fx, 20.5, fz), "foot" + n, group=0 if sx == sz else 1)
        for k in (-1, 0, 1): s.box("foot" + n, (fx + k * 2.7, 22.8, fz - 4.4), (2.3, 2.4, 3), st2, bev=.5, t=(.8, .6), key=("toe", k))
    for i in range(4): s.chain([f"lamp{i}"], .10, .90, 1.6); s.chain([f"ivy{i}"], .14, .86, 1.2)
    for i in range(2): s.chain([f"shide{i}"], .16, .84, 1.4)
    s.chain(["bell", "clapper"], .07, .93, .55, .3); s.chain(["ropeS"], .06, .94, .5, .3)
    return s


def lantern_paper(hot, edge, k=1.):
    hot, edge = hx(hot), hx(edge)
    def f(c):
        rib = np.abs((c.V / .8) % 1 - .5) * 2; t = np.abs(c.v - .5) * 2; rgb = mix(hot, edge, t ** 1.6) * (.72 + .28 * step(.05, .35, rib))[..., None]; return rgb, rgb * k * (.95 - .35 * t)[..., None], None
    return f
def leaves(a="#6f8f3e", b="#33491e"):
    a, b = hx(a), hx(b)
    def f(c):
        d1, d2, i = worley(np.stack([c.U, c.V, c.U * 0 + c.seed], -1), 1.05, 3); return mix(b, a, sat(i * .8 + .4 * (1 - d1))), None, ((d1 < .47) & (np.abs(c.u - .5) < .5 - .3 * c.v)).astype(float)
    return f


# ================================================================ Higama, the kiln-backed crab
def kiln_crab():
    s = Boss("kiln_crab", (256, 256)); B = s.bone; sh = shell(); B("hull", "root", 0, 12, 0); iron = plain("#3a3634", .3, .8, hi=.5)
    s.lathe("hull", [(.1, -5.4), (5, -5.2), (9.5, -3.8), (12.6, -1.2), (13.6, .8), (12.8, 2.2)], 18, sh, at=(0, 12, 0), sq=(1, .8), smooth="uv"); s.lathe("hull", [(12.8, 2.2), (10.5, 4.4), (6, 5.8), (.1, 6)], 18, shell(under="#ead9b8", y=(2, 9)), at=(0, 12, 0), sq=(1, .8), smooth="uv")
    for i in range(16):  # rim spines
        a = 2 * pi * (i + .5) / 16; q = np.array([sin(a) * 13.4, 12.6, -cos(a) * 10.7]); o = np.array([sin(a), -.18, -cos(a)]); s.tube("hull", [q, q + o * 1.8, q + o * 3.0 + (0, -.8, 0)], [1.1, .7, .05], sh, n=5, key="spine")
    # kiln
    bk = brick(); B("kiln", "hull", 0, 9, 1)
    s.lathe("kiln", [(9.4, 2), (9.6, -1), (9.2, -5), (7.6, -9.5), (4.8, -12.8), (3.2, -13.8)], 18, bk, at=(0, 7.4, 1.4), smooth="uv"); s.torus("kiln", (0, 8.6, 1.4), 9.5, [(.9, -1), (.9, .8), (-.6, .8), (-.6, -1)], 18, brick(h=1.8, w=3, crack=0))
    B("stack", "kiln", 0, -6, 1.6); s.lathe("stack", [(3.4, 0), (2.9, -4), (2.5, -9), (2.7, -10)], 12, brick(h=1.3, w=2.2, soot=(-24, -8), crack=.6), at=(0, -5.8, 1.6), smooth="uv"); s.torus("stack", (0, -16.2, 1.6), 2.9, [(.7, -.7), (.7, .7), (-.9, .7), (-.9, -.7)], 12, brick(h=1.4, w=2, soot=(-30, -10), crack=0)); s.lathe("stack", [(2.2, 0), (.05, .3)], 12, ember(), at=(0, -15.9, 1.6), ao=False)
    for a in range(3): t = 2 * pi * a / 3; s.tube("stack", [(sin(t) * 2.6, -16.5, 1.6 - cos(t) * 2.6), (sin(t) * 2.4, -20, 1.6 - cos(t) * 2.4)], .32, iron, n=5, key="capleg")
    s.lathe("stack", [(.1, -2.4), (1, -2.3), (3.2, -.6), (4, .2), (3.4, .3), (.1, -.6)], 12, glaze("#3e7f78", "#1f4c4a", at=.2), at=(0, -19.8, 1.6))
    # stoke hole at the back, with arch, fire bed and a hinged iron door
    s.box("kiln", (0, 3.6, 10.2), (7.6, 8, 1.2), ember(k=1.1), ao=False, only=("back",)); s.torus("kiln", (0, 3, 10.2), 4, [(1.2, -1.2), (1.2, 1.2), (-.2, 1.2), (-.2, -1.2)], 10, brick("#9a8f80", "#5e564c", h=1.5, w=2, soot=(-9, 2), crack=0), rot=(90, 0, 0), arc=(-90, 90)); [s.box("kiln", (x * 4.5, 5.6, 10.2), (1.4, 5.2, 2.4), brick("#9a8f80", "#5e564c", h=1.5, w=2, crack=0), bev=.2) for x in (-1, 1)]
    B("door", "kiln", 3.9, 3.6, 11.4); s.box("door", (0, 4.2, 11.8), (7.4, 6.4, .7), iron, bev=.25); [s.box("door", (x, 4.2, 12.3), (1, 6.8, .5), iron, bev=.15) for x in (-2, 2)]; s.box("door", (-2.9, 4.2, 12.8), (.8, 2.4, .8), plain("#b07a34", .2), bev=.2); [s.box("door", (0, 2.6 + i * 1.6, 12.2), (3, .55, .2), glowing("#ff9a3c"), ao=False, key="grate") for i in range(3)]
    for x in (-1, 1):  # glowing spy holes and shelf pots
        s.lathe("kiln", [(1.6, 0), (1.6, .8), (1.0, .9)], 10, brick("#9a8f80", "#5e564c", crack=0), at=(x * 8.9, 1, -1.5), rot=(0, 0, x * -76)); s.lathe("kiln", [(1.1, .5), (.05, .5)], 10, ember(), at=(x * 8.9, 1, -1.5), rot=(0, 0, x * -76), ao=False)
    pots = [("#3e7f78", "#1f4c4a"), ("#7a4a88", "#3a2148"), ("#c07a3a", "#6a3a18"), ("#5a7a9a", "#26384e")]
    def pot(b, c, r, i, h=1.): s.lathe(b, [(.6 * r, 0), (1.0 * r, -.7 * r * h), (1.12 * r, -1.4 * r * h), (.75 * r, -2.1 * r * h), (.52 * r, -2.3 * r * h), (.7 * r, -2.6 * r * h), (.45 * r, -2.5 * r * h)], 12, glaze(*pots[i % 4], at=.45), at=c, key=("pot", i % 4))
    B("shelf", "kiln", 0, 2, -7); s.box("shelf", (0, 2.4, -9.2), (13, .8, 4), wood("#8a5a34", "#46281a", 0), bev=.2); [s.box("shelf", (x * 5, 4, -8.6), (.9, 3, 2.4), wood("#8a5a34", "#46281a", 1), bt=(1, .3)) for x in (-1, 1)]; pot("shelf", (-4.6, 2, -9.3), 1.5, 0); pot("shelf", (-.6, 2, -9.2), 1.9, 1, .8); pot("shelf", (3.8, 2, -9.4), 1.5, 2, 1.1)
    for i, (x, z) in enumerate(((-1, 5), (1, 5), (1, -2))):  # pots swinging on ropes
        n = f"hang{i}"; X = x * 10.6; B(n, "kiln", X, -.6, z); s.tube("kiln", [(X * .7, 0, z), (X * 1.04, -1, z)], .4, wood("#8a5a34", "#46281a", 0), n=5, key="peg"); s.tube(n, [(X, -.8, z), (X, 2.6, z)], .22, rope(), n=4, key="hr"); pot(n, (X, 5.6, z), 1.5, i + 1)
    # face: stalked eyes, feelers, mouth plates
    B("head", "hull", 0, 12, -10); s.box("head", (0, 12.6, -10.4), (10, 3.6, 3.4), sh, bev=1, t=(.8, .7))
    for x, n in ((1, "L"), (-1, "R")):
        B("stalk" + n, "head", x * 3.2, 11, -10.6); B("eye" + n, "stalk" + n, x * 4.4, 5.4, -11.8); s.tube("stalk" + n, [(x * 3.2, 11.4, -10.6), (x * 3.9, 8, -11.5), (x * 4.4, 5.6, -11.8)], [.95, .7, .9], sh, n=6); s.ball("eye" + n, (x * 4.5, 4.4, -11.9), 1.75, eyeball("#ffb02e", slit=(.95, .16)), 12, 8, turn=0, arc=(180, 540)); s.lathe("eye" + n, [(1.9, .5), (1.95, 0), (1.5, -1.0), (.1, -1.75)], 10, sh, at=(x * 4.5, 4.2, -11.6), rot=(-14, 0, 0), key="lid")
        fe = [(x * 1.6, 11.6, -12), (x * 3.4, 9, -15.4), (x * 6.4, 7.2, -18), (x * 10, 7.4, -19.6), (x * 13, 9, -20)]; bs = [B(f"feel{n}{i}", "head" if i == 0 else f"feel{n}{i-1}", *fe[i]) for i in range(4)]; s.tube([bs[0], bs[1], bs[2], bs[3], bs[3]], fe, [.45, .36, .28, .2, .05], plain("#c8643c", .2), n=5); s.chain(bs, .20, .80, 1.2)
        B("mand" + n, "head", x * 1.2, 13.6, -12); s.box("mand" + n, (x * 1.5, 15.2, -12.6), (2, 4.2, 1.4), shell("#d8c4a0", "#a8875c", y=(40, 41)), bev=.4, bt=(.6, .8), rot=(8, 0, x * 6)); B("palp" + n, "head", x * 3, 13.4, -11.8); s.box("palp" + n, (x * 3.3, 14.8, -12.3), (1.3, 3.4, 1.1), sh, bev=.3, bt=(.5, .7), rot=(0, 0, x * -10))
    # claws
    sc = shell("#567a8a", "#26404c", y=(10, 17)); tipc = lambda y=(10, 17): shell("#567a8a", "#26404c", y=y, tip=(.45, .7, "#2a1c1a"))
    for x, n, k in ((-1, "R", 1.35), (1, "L", .95)):
        S, E_, W = np.array([x * 10.5, 12.5, -6.5]), np.array([x * 18, 9.5, -9.5]), np.array([x * 16.5, 9.5, -16]); B("arm" + n, "hull", *S); B("fore" + n, "arm" + n, *E_); B("claw" + n, "fore" + n, *W); s.tube("arm" + n, [S, (S + E_) / 2, E_], [1.7 * k, 2.1 * k, 1.7 * k], sc, n=8); s.ball("fore" + n, E_, 2.0 * k, sc, 8, 5); s.tube("fore" + n, [E_, (E_ + W) / 2 + (x * .4, 0, 0), W], [1.7 * k, 2.2 * k, 1.5 * k], sc, n=8)
        s.tube("claw" + n, [W, W + np.array([0, 0, -2.2]) * k, W + np.array([-x * .3, -.2, -5]) * k, W + np.array([-x * .6, 0, -8.2]) * k], [1.6 * k, 3.3 * k, 3.9 * k, 2.4 * k], sc, n=10, smooth="uv", flat=.72 if n == "R" else .6)
        F = W + np.array([x * 1.6, 0, -6.6]) * k; s.tube("claw" + n, [F, F + np.array([x * 1.0, 0, -3.2]) * k, F + np.array([x * .6, 0, -6.4]) * k, F + np.array([-x * 1.0, 0, -8.8]) * k], [1.9 * k, 1.6 * k, 1.1 * k, .08], tipc(), n=7, flat=.8)
        M = W + np.array([-x * 2.2, 0, -6.2]) * k; B("pinch" + n, "claw" + n, *M); s.tube("pinch" + n, [M, M + np.array([-x * 1.3, 0, -3.2]) * k, M + np.array([-x * .9, 0, -6.6]) * k, M + np.array([x * .8, 0, -9.0]) * k], [1.6 * k, 1.5 * k, 1.0 * k, .08], tipc(), n=7, flat=.8)
        for i in range(3):
            for b, base, sg in (("claw" + n, F, -x), ("pinch" + n, M, x)): q = base + np.array([sg * (.9 - i * .15) + (x if b[0] == "c" else -x) * .7, 0, -2 - i * 1.7]) * k; s.box(b, q, np.array([1.0, .9, 1.1]) * k, plain("#e6d6b4", .15), bev=.25, key=("ctooth", n))
        for i in range(4): a = 40 + i * 32; q = W + np.array([x * cos(math.radians(a)) * 2.4, -sin(math.radians(a)) * 3.0, -2.2 - i * 1.3]) * k; s.tube("claw" + n, [q, q * 1. + np.array([x * cos(math.radians(a)) * 1.2, -sin(math.radians(a)) * 1.5, 0]) * k], [.7 * k, .05], sc, n=5, key=("cbump", n))
    # six walking legs
    lg = shell("#567a8a", "#26404c", y=(12, 26)); lt = shell("#567a8a", "#26404c", y=(12, 30), tip=(.5, .8, "#2a1c1a"))
    for i, (ang, r) in enumerate(((62, 1.), (96, 1.06), (130, 1.))):
        for x, n in ((1, "L"), (-1, "R")):
            a = math.radians(ang); o = np.array([sin(a) * x, 0, -cos(a)]); H = np.array([o[0] * 10.5, 14, o[2] * 8]); K = H + o * 9.5 * r + (0, -4.6, 0); T = H + o * 14.5 * r; T[1] = 24; m = f"{n}{i}"; B("thigh" + m, "hull", *H); B("shin" + m, "thigh" + m, *K)
            s.tube("thigh" + m, [H, H + (K - H) * .35, H + (K - H) * .75, K], [1.5, 2.0, 1.7, 1.3], lg, n=8, key=("lt", i, n), smooth="uv"); s.ball("shin" + m, K, 1.45, lg, 8, 5, key="lk"); s.tube("shin" + m, [K, K + (T - K) * .3, K + (T - K) * .7, T], [1.2, 1.35, .8, .06], lt, n=7, key=("ls", i, n)); s.leg("thigh" + m, "shin" + m, T, group=(i + (x > 0)) % 2)
    for i in range(3): s.chain([f"hang{i}"], .09, .92, 1.6)
    for n in "LR": s.chain(["stalk" + n, "eye" + n], .30, .74, .7, .5)
    return s


# ================================================================ Oribe, the loom shade
def loom_shade():
    s = Boss("loom_shade", (256, 256)); B = s.bone; wd = lambda ax, p=None: wood("#7a4c30", "#35200f", ax, paint=p); gold = brass(patina=.05); por = porcelain(False); B("hull", "root", 0, 4, 0); B("chest", "hull", 0, 2, 0)
    navy = dict(a="#27305e", b="#5f8fae"); red = dict(a="#a8324a", b="#e0a24a")
    # robes: pleated bells bound to a chain of hip bones so the hem trails behind
    sk = [B("skirt0", "hull", 0, 5, 0), B("skirt1", "skirt0", 0, 10.5, 0), B("skirt2", "skirt1", 0, 16, 0), B("skirt3", "skirt2", 0, 20.5, 0)]
    def bell(prof, mat, star, at=(0, 0, 0), arc=(0, 360), n=28): T = [p[1] for p in prof]; ln = np.concatenate([[0], np.cumsum([math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(prof, prof[1:])])]); ln = ln / ln[-1]; s.lathe(lambda u, v: sk[min(3, int(np.searchsorted([7, 12.5, 18], np.interp(v, ln, T))))], prof, n, mat, at=at, star=star, arc=arc, smooth="uv", sq=(1, .82))
    bell([(3.1, 3.5), (4.6, 7), (6.6, 12), (8.6, 17), (10.4, 21), (11.4, 24.5)], cloth(red["a"], red["b"], dots, hem="#e6b84e", scale=5, fray=2.4), .1)
    bell([(3.4, 3.2), (5.2, 6.5), (7.4, 11), (9.6, 15.5), (11.2, 18.4)], cloth(navy["a"], navy["b"], asanoha, hem="#d9a840", scale=7, fray=1.0, glow=.25), .12, arc=(22, 338))
    s.lathe("chest", [(1.6, -5.4), (3.6, -4.4), (4.4, -2.4), (4.0, .6), (3.2, 3.6)], 14, cloth(navy["a"], navy["b"], asanoha, scale=7), at=(0, 0, 0), sq=(1, .68), smooth="uv"); s.lathe("chest", [(3.7, -.2), (3.95, .4), (3.9, 3.0), (3.6, 3.7)], 14, cloth("#c8923a", "#7a2436", yagasuri, scale=3), at=(0, .4, 0), sq=(1, .72), smooth="uv"); s.torus("chest", (0, 2.2, 0), 3.95, [(.3, -.25), (.3, .25), (-.2, 0)], 14, rope("#e8463c", "#8a1c22")); s.ball("chest", (0, 2.2, -3.0), .9, glowing("#6ff5da", .9), 8, 5, ao=False)
    for x in (-1, 1): s.tube("chest", [(x * 1.2, -5.8, .6), (x * 1.9, -4.4, -1.6), (x * .6, -1.6, -3.0), (-x * 1.2, .6, -2.8)], [.55, .7, .7, .6], cloth("#f0e6d2", "#c8b48a"), n=5, flat=.5); s.tube("chest", [(x * 1.7, -5.7, .6), (x * 2.6, -4.2, -1.5), (x * 1.3, -1.4, -3.0), (-x * .6, .8, -2.7)], [.5, .6, .6, .5], cloth("#c23a50", "#e0a24a"), n=5, flat=.5)
    for x in (-1, 1):  # big bow at the back
        n = "bow" + "RL"[x > 0]; B(n, "chest", 0, 1.8, 3.2); s.sheet(n, lambda u, v, x=x: np.stack([x * (np.asarray(u) * 6.4), 1.8 + (np.asarray(v) - .5) * (1.6 + 4.6 * np.sin(np.asarray(u) * 2.6)) - np.asarray(u) * 1.2, 3.4 + np.sin(np.asarray(u) * pi) * 2.0 + .4 * np.sin(np.asarray(v) * 12)], -1), 5, 4, 7, 6, cloth("#c8923a", "#7a2436", yagasuri, scale=3), key="bow"); n2 = "tie" + "RL"[x > 0]; B(n2, "chest", 0, 3, 3.6); s.sheet(n2, lambda u, v, x=x: np.stack([x * (.6 + np.asarray(v) * 2.4) + (np.asarray(u) - .5) * 2.4, 3 + np.asarray(v) * 9.5, 3.8 + np.asarray(v) * 1.2 + .3 * np.sin(np.asarray(u) * 9)], -1), 2, 4, 2.4, 9.5, cloth("#c8923a", "#7a2436", yagasuri, hem="#f0d080", scale=3, fray=.8), key="tie"); s.chain([n2], .12, .86, 1.5)
    # head: porcelain face, hair, needles as hairpins
    B("neck", "chest", 0, -4.6, 0); B("head", "neck", 0, -6.8, -.2); s.tube("neck", [(0, -4.4, .2), (0, -7, 0)], [1.15, 1.0], por, n=8); s.ball("head", (0, -10, -.4), 3.3, porcelain(), 18, 12, sy=1.28, sq=(.92, 1), arc=(180, 540)); s.ball("head", (0, -10.6, .55), 3.65, hair(), 14, 9, sy=1.22, cut=(0, .78), arc=(62, 298)); s.ball("head", (0, -15.2, 1.6), 2.1, hair(), 10, 6, sy=.85)
    for x in (-1, 1): s.sheet("head", lambda u, v, x=x: np.stack([x * (.2 + np.asarray(u) * 3.4), -14.2 + np.asarray(u) ** 2 * 3.2 + np.asarray(v) * (1.6 + 1.6 * np.asarray(u)), -2.6 - 1.4 * np.cos(np.asarray(u) * 1.5) + .1 * np.asarray(v)], -1), 5, 2, 4, 3, hair(), key="fringe")
    for i, (x, z, w) in enumerate(((-3.3, -.8, 2.0), (3.3, -.8, 2.0), (-2.6, 2.6, 3.4), (2.6, 2.6, 3.4), (0, 3.4, 4.0))):
        L = 19 if i > 1 else 13; bs = [B(f"lock{i}{j}", "head" if j == 0 else f"lock{i}{j-1}", x, -10 + j * L / 4, z + j * .35) for j in range(4)]; s.sheet(lambda u, v, bs=bs: bs[min(3, int(v * 4 + .01))], lambda u, v, x=x, z=z, w=w, L=L: np.stack([x + (np.asarray(u) - .5) * w * (1 - .35 * np.asarray(v)) * (.3 if abs(x) > 3 else 1), -10.6 + np.asarray(v) * L, z + (np.asarray(u) - .5) * (w * .9 if abs(x) > 3 else 0) + np.asarray(v) * 1.4 + .5 * np.sin(np.asarray(u) * 6)], -1), 3, 6, w * 1.2, L, hair(), key=("lock", i // 2)); s.chain(bs, .16, .80, 1.5)
    for i, a in enumerate((-64, -34, -8, 22, 52)): d = np.array([sin(math.radians(a)), -cos(math.radians(a)), .25]); o = np.array([0, -14.8, 1.8]); s.tube("head", [o, o + d * 4, o + d * 7.6, o + d * 8.4], [.28, .34, .5, .1], gold, n=5, key="pin"); s.ball("head", o + d * 6.6, .7, glowing(("#ff6a88", "#6ff5da")[i % 2], .8), 6, 4, key=("bead", i % 2), ao=False)
    # four arms with hanging sleeves
    for j, (y, z, ang) in enumerate(((-3.4, 0, 0), (-1.0, .8, 1))):
        for x, n in ((-1, "R"), (1, "L")):
            m = n + str(j); S = np.array([x * 3.8, y, z]); E_ = S + ((x * 4.2, 4.6, .6) if j == 0 else (x * 6.4, 1.6, 1.4)); W = E_ + ((x * .8, 4.2, -3.6) if j == 0 else (x * 3.6, -3.4, -3.2)); B("arm" + m, "chest", *S); B("fore" + m, "arm" + m, *E_); B("hand" + m, "fore" + m, *W); mt = cloth(navy["a"], navy["b"], asanoha, scale=7) if j == 0 else cloth(red["a"], red["b"], dots, scale=5)
            s.tube("arm" + m, [S, (S + E_) / 2, E_], [1.7, 1.6, 1.5], mt, n=8, key=("ua", j)); s.tube("fore" + m, [E_, E_ + (W - E_) * .5, E_ + (W - E_) * .86], [1.45, 2.0, 2.7], mt, n=10, key=("fa", j), cap=False)
            sl = "slv" + m; q = E_ + (W - E_) * .5; B(sl, "fore" + m, *q); s.sheet(sl, lambda u, v, q=q, a=E_, b=W: a[None, None] * 0 + np.stack([a[0] + (b[0] - a[0]) * (.1 + .8 * np.asarray(u)), a[1] + (b[1] - a[1]) * (.1 + .8 * np.asarray(u)) + .9 + np.asarray(v) * 6.4, a[2] + (b[2] - a[2]) * (.1 + .8 * np.asarray(u)) + .25 * np.sin(np.asarray(v) * 7)], -1), 3, 4, 5, 6.4, cloth(*(navy.values() if j == 0 else red.values()), asanoha if j == 0 else dots, hem="#d9a840", scale=7 if j == 0 else 5), key=("sl", j)); s.chain([sl], .13, .86, 1.3)
            d = (W - E_) / np.linalg.norm(W - E_); s.tube("hand" + m, [W - d * .8, W, W + d * 1.4], [.55, .6, .75], por, n=6, key="palm", flat=.6)
            for k in range(4): sp = np.array([x * (k - 1.5) * .34, -.1 * k, 0]); s.tube("hand" + m, [W + d * 1.2 + sp, W + d * 2.4 + sp * 1.5, W + d * 3.6 + sp * 1.7 + (0, .5, 0)], [.24, .2, .05], por, n=4, key="fing")
            if j == 0: s.tube("hand" + m, [W + d * 1.6 + (0, .4, 5), W + d * 1.6 + (0, .2, 0), W + d * 1.6 + (0, 0, -9), W + d * 1.6 + (0, 0, -12)], [.1, .42, .34, .04], gold, n=6, key="needle")
    # the loom
    B("loom", "hull", 0, 0, 7); Z = 8.2
    for x in (-1, 1): s.lathe("loom", [(1.3, -21), (1.7, -20), (1.0, -18.6), (1.25, -10), (1.6, -9), (1.25, -8), (1.1, 0), (1.6, 1), (1.2, 2), (1.3, 12), (1.8, 13), (1.2, 15)], 8, wd(1), at=(x * 15, 3, Z), key="post"); s.ball("loom", (x * 15, -19.6, Z), 1.8, gold, 8, 6, key="knob")
    for y, r in ((-15, 1.35), (15, 1.5)): s.tube("loom", [(-17.5, y, Z), (0, y, Z), (17.5, y, Z)], r, wd(0), n=8, cap=False); [s.lathe("loom", [(.1, -.8), (2.1, -.6), (2.1, .6), (.1, .8)], 10, gold, at=(x * 17.4, y, Z), rot=(0, 0, 90), key="hub") for x in (-1, 1)]
    for x in (-1, 1):  # cog wheels
        n = "cog" + "RL"[x > 0]; B(n, "loom", x * 17.6, 2, Z); s.torus(n, (x * 17.6, 2, Z), 4.2, [(.6, -.6), (.6, .6), (-.8, .6), (-.8, -.6)], 14, wd(1), rot=(0, 0, 90), key="cog"); [s.box(n, (x * 17.6, 2 + cos(a * pi / 5) * 5.3, Z + sin(a * pi / 5) * 5.3), (1.3, 1.5, 1.5), wd(1), rot=(math.degrees(a * pi / 5), 0, 0), key="tooth", bev=.2) for a in range(10)]; [s.box(n, (x * 17.6, 2, Z), (.8, 7.8, .9), wd(1), rot=(a * 60, 0, 0), key="spoke") for a in range(3)]; s.lathe(n, [(.1, -1), (1.2, -.8), (1.2, .8), (.1, 1)], 8, gold, at=(x * 17.6, 2, Z), rot=(0, 0, 90), key="chub")
    warp = lambda c: (mix(hx("#e8dcc4"), hx("#c23a50"), (np.floor(c.U / 1.1) % 4 == 0).astype(float)) * (.85 + .2 * vnoise(c.P, 1.5, 3))[..., None], None, ((c.U / .55) % 1 < .36).astype(float))
    s.sheet("loom", lambda u, v: np.stack([(np.asarray(u) - .5) * 25, -14.6 + np.asarray(v) * 17, Z - .3 + 0 * np.asarray(u)], -1), 1, 1, 25, 17, warp, smooth="", ao=False)
    ta = [B(f"weave{j}", "loom" if j == 0 else f"weave{j-1}", 0, 1.5 + j * 6.4, Z - 1.2) for j in range(4)]; s.sheet(lambda u, v: ta[min(3, int(v * 4 + .01))], lambda u, v: np.stack([(np.asarray(u) - .5) * 25 * (1 - .06 * np.asarray(v)), 1 + np.asarray(v) * 26, Z - 1.2 + .5 * np.sin(np.asarray(u) * 14) * np.asarray(v) + np.asarray(v) * 2.5], -1), 10, 8, 25, 26, tapestry()); s.chain(ta[1:], .14, .84, 1.2)
    for j in range(2): n = f"heddle{j}"; B(n, "loom", 0, -6, Z - 1.6 - j * 1.6); [s.tube(n, [(-13, y, Z - 1.6 - j * 1.6), (13, y, Z - 1.6 - j * 1.6)], .45, wd(0), n=5, cap=False, key="hbar") for y in (-9.4, -3)]; s.sheet(n, lambda u, v, j=j: np.stack([(np.asarray(u) - .5) * 25, -9.4 + np.asarray(v) * 6.4, Z - 1.6 - j * 1.6 + 0 * np.asarray(u)], -1), 1, 1, 25, 6.4, lambda c: (np.ones(c.U.shape + (3,)) * hx("#d8c08a"), None, ((c.U / 1.1) % 1 < .2).astype(float)), smooth="", ao=False, key="hed")
    for i, col in enumerate(("#c23a50", "#4fb8a8", "#e0a24a", "#6a5ac0", "#c23a50")): x = -10 + i * 5; n = f"spool{i}"; B(n, "loom", x, -17.6, Z); s.lathe(n, [(.1, -1.9), (1.3, -1.8), (1.3, -1.4), (.8, -1.3), (1.15, 0), (.8, 1.3), (1.3, 1.4), (1.3, 1.8), (.1, 1.9)], 8, thread(col), at=(x, -17.9, Z), rot=(0, 0, 90))
    for i in range(4):  # folded limbs that open like a spider's legs in the second phase
        x = (-1, 1)[i % 2]; y = (-11, 9)[i // 2]; n = f"limb{i}"; K = np.array([x * 15, y, Z + 3.]); E_ = K + (0, (12, -12)[i // 2], 1.4); T = E_ + (0, (-15, 15)[i // 2], 1.2); B(n + "a", "loom", *K); B(n + "b", n + "a", *E_); s.tube(n + "a", [K, (K + E_) / 2, E_], [1.2, 1.0, .9], wd(1), n=6, key="limb"); s.ball(n + "b", E_, 1.2, gold, 8, 5, key="ljoint"); s.tube(n + "b", [E_, E_ + (T - E_) * .5, T], [.8, .6, .05], gold, n=6, key="lneedle")
    B("orbit", "hull", 0, 4, 0)
    for i in range(3): a = 2 * pi * i / 3; n = f"shuttle{i}"; q = np.array([sin(a) * 15, 6, -cos(a) * 15]); B(n, "orbit", *q); t = np.array([cos(a), 0, sin(a)]); s.tube(n, [q - t * 3.6, q - t * 1.8, q, q + t * 1.8, q + t * 3.6], [.05, .8, 1.1, .8, .05], wd(0), n=6, flat=.6, key="shut"); s.ball(n, q + (0, -.35, 0), .85, thread("#6ff5da", .7), 8, 5, key="sthr", ao=False)
    return s


def thread(col, glow=0.):
    col = hx(col)
    def f(c): s_ = .5 + .5 * np.sin(c.V * 16 + c.U * 1.2); rgb = col * (.6 + .5 * s_)[..., None]; return rgb, (rgb * glow if glow else None), None
    return f
def tapestry():  # the cloth on the loom: night sea, moon and mountains, with a glowing woven eye pattern along the hem
    def f(c):
        w = .85 + .15 * np.sin(c.U * 12.6) * np.sin(c.V * 12.6); u, v = c.u * c.W / c.H, c.v; cx = .5 * c.W / c.H; rgb = mix(hx("#1c2450"), hx("#8a3a5a"), v * 1.1); r = np.hypot(u - cx - .16, v - .27); g = np.zeros(c.U.shape + (3,)); m = 1 - step(.105, .112, r); rgb = mix(rgb, hx("#f3e2b0"), m); g += hx("#f3e2b0") * (m * .5)[..., None]
        for k, (y0, col) in enumerate(((.46, "#39406e"), (.55, "#2a5a66"), (.64, "#1d3a4a"))): h = y0 + .10 * np.abs(((u * (1.6 + k * .5) + k * .37) % 1) - .5) * 2 - .05; rgb = mix(rgb, hx(col) * (.8 + .4 * (((v * 30) % 1) < .5))[..., None], (v > h).astype(float))
        s_ = seigaiha(u * 7, v * 7); q = (v > .72); rgb = np.where(q[..., None], mix(hx("#16324a"), hx("#58b0b8"), s_), rgb); e = (v > .9); x = (u * 9) % 1 - .5; y = (v - .95) / .04; ey = np.hypot(x / .4, y / .8); rgb = np.where(e[..., None], hx("#5a1830"), rgb); mm = (e & (ey < 1)); rgb = np.where(mm[..., None], hx("#6ff5da") * (.35 + .65 * (ey < .45))[..., None], rgb); g += hx("#6ff5da") * (mm * (.3 + .7 * (ey < .45)))[..., None]; b = (np.minimum(c.u, 1 - c.u) * c.W < .9); rgb = np.where(b[..., None], hx("#d9a840") * (.7 + .3 * (((c.V * 1.2) % 1) < .5))[..., None], rgb); g = g * (~b)[..., None]
        return rgb * w[..., None], g, (c.H - c.V > 1.6 * vnoise(np.stack([c.U, c.U * 0, c.U * 0], -1), 1.8, 3)).astype(float)
    return f


# ================================================================ Miotsukushi, the lantern ray
def lantern_ray():
    s = Boss("lantern_ray", (256, 300)); B = s.bone; B("hull", "root", 0, 10, 0); top, bot = manta(), manta(False)
    wb = {0: "hull"}
    for sg, n in ((1, "L"), (-1, "R")):
        p = "hull"
        for i, x in enumerate((7, 12, 17, 22, 27)): p = B(f"wing{n}{i}", p, sg * x, 10, 1 + i * 1.1); wb[(sg, i)] = p
    def wbone(u, v): x = (u * 2 - 1) * 32; a = abs(x); return "hull" if a < 7 else wb[(1 if x > 0 else -1, min(4, int((a - 7) / 5)))]
    le = lambda a: -11 + 20.5 * a ** 1.75; te = lambda a: 15 - 9 * np.sin(np.minimum(a, 1) * pi * .62) + 6.8 * a ** 3
    def surf(sign):
        def f(u, v):
            u, v = np.broadcast_arrays(np.asarray(u, float), np.asarray(v, float)); x = u * 2 - 1; a = np.abs(x); z0, z1 = le(a), te(a) + .5 * np.sin(a * 22) * step(.3, .9, a); vv = v if sign < 0 else 1 - v; z = z0 + (z1 - z0) * vv
            th = (5.4 * (1 - step(.0, .42, a)) + 1.5 * (1 - a) + .12) * np.sin(np.clip(vv, 0, 1) ** .72 * pi) ** .75; return np.stack([x * 32, 10 - 1.2 * a ** 2 * 2 + sign * th * (1.05 if sign < 0 else .62), z], -1)
        return f
    s.sheet(wbone, surf(-1), 32, 12, 68, 28, top, ref=None); s.sheet(wbone, surf(1), 32, 12, 68, 28, bot, ref=None)
    # horns, mouth, eyes
    for sg, n in ((1, "L"), (-1, "R")):
        pts = [(sg * 5.4, 10.4, -8), (sg * 6.6, 10.6, -12), (sg * 6.6, 11.4, -15.6), (sg * 5.2, 12.8, -18.2)]; bs = [B(f"horn{n}{i}", "hull" if i == 0 else f"horn{n}{i-1}", *pts[i]) for i in range(3)]; s.tube([bs[0], bs[1], bs[2], bs[2]], pts, [2.2, 2.1, 1.5, .1], top, n=8, flat=.42); s.chain(bs, .22, .80, .9)
        s.ball("hull", (sg * 7.6, 8.7, -7.4), 1.5, eyeball("#bff6ff", slit=(.42, .30), at=.5), 12, 8, arc=(180, 540), rot=(0, -sg * 62, 0)); s.torus("hull", (sg * 7.4, 8.7, -7.3), 1.5, [(.45, -.4), (.45, .4), (-.2, .4), (-.2, -.4)], 12, top, rot=(90, -sg * 62, 0))
    B("jaw", "hull", 0, 12, -8); s.box("hull", (0, 11.2, -9.9), (9.4, 1.6, 1.4), plain("#0a1220", .1), ao=False); s.box("jaw", (0, 12.7, -9.4), (9.8, 1.1, 3), manta(False), bev=.4)
    # rope harness with small lamps along the spine
    for z in (-2.5, 6): s.tube("hull", [(-9.4, 9.4, z), (-6.4, 5.6, z), (0, 3.5, z), (6.4, 5.6, z), (9.4, 9.4, z)], .5, rope(), n=6, cap=False, key="harn")
    s.tube("hull", [(0, 5.4, -7.6), (0, 3.4, -2.5), (0, 3.2, 2), (0, 3.6, 6), (0, 6.6, 12)], .5, rope(), n=6, cap=False)
    def lamp(b, c, r, k, hot="#ffe2a0", edge="#f0943c", tas=True):
        x, y, z = c; s.lathe(b, [(.25 * r, -1.5 * r), (.9 * r, -1.35 * r), (1.0 * r, -1.0 * r), (.7 * r, -1.0 * r)], 10, brass(patina=.1), at=c, key=("lt", k)); s.lathe(b, [(.72 * r, -1.02 * r), (1.08 * r, -.5 * r), (1.12 * r, .2 * r), (.72 * r, .9 * r)], 10, lantern_paper(hot, edge), at=c, key=("lp", k), ao=False); s.lathe(b, [(.72 * r, .86 * r), (.8 * r, 1.1 * r), (.2 * r, 1.25 * r)], 10, brass(patina=.1), at=c, key=("lb", k))
        if tas: s.tube(b, [(x, y + 1.2 * r, z), (x, y + 1.9 * r, z), (x, y + 2.8 * r, z)], [.12 * r, .3 * r, .05], plain("#c23a34"), n=5, key=("lq", k))
    for i, (x, y, z) in enumerate(((-4.4, 3.2, -2.5), (4.4, 3.2, -2.5), (-4.4, 3.2, 6), (4.4, 3.2, 6), (0, 1.2, 1.8))): n = f"back{i}"; B(n, "hull", x, y + 1.6, z); lamp(n, (x, y - .4, z), 1.45, 0, tas=False); s.chain([n], .2, .82, -1.2)
    # the lure: a bending pole with the great lantern
    lp = [(0, 6.5, -7), (0, -1, -8), (0, -6.6, -11.5), (0, -9.2, -16.5), (0, -8.4, -21)]; bs = [B(f"lure{i}", "hull" if i == 0 else f"lure{i-1}", *lp[i]) for i in range(4)]; s.tube([*bs, bs[3]], lp, [1.3, .95, .75, .6, .45], top, n=8, cap=False); s.chain(bs, .24, .82, .5)
    B("lamp", "lure3", 0, -8.4, -21); s.chain(["lamp"], .08, .93, 1.5, .4); s.tube("lamp", [(0, -8.4, -21), (0, -6, -21)], .25, rope(), n=5); lamp("lamp", (0, -.4, -21), 3.9, 1, "#fff3cc", "#ffb24a")
    s.lathe("lamp", [(.3, -2.6), (3, -1.2), (5.4, -.1), (6.2, -.3), (5, .5), (1, 0)], 12, tiles("#7a2f3c", "#3a141c", w=2, h=1.6, mossy=.1), at=(0, -4.6, -21)); [s.tube("lamp", [(sin(a) * 5.8, -4.6, -21 - cos(a) * 5.8), (sin(a) * 5.9, -2.8, -21 - cos(a) * 5.9), (sin(a) * 5.9, -1.6, -21 - cos(a) * 5.9)], [.15, .5, .4], brass(patina=0), n=5, key="chime") for a in (0.8, 2.36, 3.93, 5.5)]
    # tail
    tp = [(0, 10, 13)] + [(0, 10 + .15 * i, 13 + i * 6.2) for i in range(1, 8)]; tb = [B(f"tail{i}", "hull" if i == 0 else f"tail{i-1}", *tp[i]) for i in range(7)]; s.tube([*tb, tb[6]], tp, [2.2, 1.6, 1.25, 1.0, .8, .65, .5, .3], top, n=8, cap=False)
    s.sheet(lambda u, v: tb[min(6, 4 + int(u * 3))], lambda u, v: np.stack([0 * np.asarray(u), 10.8 - (np.asarray(v) - .5) * (2 + 9 * np.sin(np.asarray(u) ** 1.4 * pi) ** 1.0), 41 + np.asarray(u) * 17], -1), 9, 3, 17, 10, finmat(), ao=False); B("tlamp", "tail6", 0, 11.2, 56.4); lamp("tlamp", (0, 14, 56.4), 1.5, 2, "#cff8ff", "#58b8e8"); s.chain(["tlamp"], .1, .9, 1.6)
    s.sheet("hull", lambda u, v: np.stack([0 * np.asarray(u), 5.4 - (1 - np.asarray(v)) * 5 * np.sin(np.asarray(u) * pi) ** .8 + 1.5 * np.asarray(u) ** 2, 7 + np.asarray(u) * 7 + (1 - np.asarray(v)) * 2.5], -1), 6, 2, 8, 6, finmat())
    for sg, n in ((1, "L"), (-1, "R")):  # trailing ribbons
        bs = [B(f"rib{n}{i}", "hull" if i == 0 else f"rib{n}{i-1}", sg * 4, 10.5, 13 + i * 4.6) for i in range(4)]; s.sheet(lambda u, v, bs=bs: bs[min(3, int(v * 4 + .01))], lambda u, v, sg=sg: np.stack([sg * (4 + np.asarray(v) * 2) + (np.asarray(u) - .5) * 1.8, 10.5 + .3 * np.sin(np.asarray(v) * 9), 12.6 + np.asarray(v) * 19], -1), 1, 8, 1.8, 19, finmat(), key="rib", ao=False); s.chain(bs, .14, .84, 1.5)
    return s
def finmat():
    a, b, g0 = hx("#5fb4d0"), hx("#1d4666"), hx("#8feaff")
    def f(c): n = fbm(c.P, .4, 3, 3); l = .5 + .5 * np.sin(c.U * 3.4 + n * 3); rgb = mix(b, a, sat(.2 + .6 * c.v + .3 * l)); e = 1 - step(0, .16, np.minimum(c.v, 1 - c.v) + .04 * n); return mix(rgb, g0, e * .7), g0 * (e * .55)[..., None], None
    return f


# ================================================================ Tenkyu, the storm orrery
def storm_orrery():
    s = Boss("storm_orrery", (256, 256)); B = s.bone; C = (0, 0, 0); br = brass(); B("hull", "root", *C); B("core", "hull", *C); B("shell", "hull", *C)
    s.ball("core", C, 5.2, crystal(), 12, 8, ao=False)
    for i in range(10): k = i + .5; ph = math.acos(1 - 2 * k / 10); th = pi * (1 + 5 ** .5) * k; d = np.array([cos(th) * sin(ph), cos(ph), sin(th) * sin(ph)]); s.tube("core", [d * 4.4, d * 6.2, d * (7.3 + .5 * (i % 3))], [1.3, .9, .02], crystal(k=.9), n=5, key="shard", smooth="", ao=False)
    # the star globe splits into eight petals hinged on its waist
    for h, (c0, c1) in enumerate(((.02, .485), (.515, .98))):
        for i in range(4):
            a = i * 90 + 45; n = f"petal{'UD'[h]}{i}"; r = math.radians(a); B(n, "shell", sin(r) * 9.2, 0, -cos(r) * 9.2); s.ball(n, C, 9.2, starglobe(), 5, 6, cut=(c0, c1), arc=(a - 44, a + 44)); s.ball(n, C, 8.7, brass("#8a5a34", "#3a2010"), 4, 4, cut=(c0, c1), arc=(a - 43, a + 43), key=("inner", h))
            q = np.array([sin(r), 0, -cos(r)]) * 9.4; s.box(n, q + (0, (-1.1, 1.1)[h], 0), (2.6, 1.6, 1), br, rot=(0, -a, 0), bev=.2, key="hinge")
    s.torus("shell", C, 9.3, [(.7, -.55), (.7, .55), (-.6, .55), (-.6, -.55)], 24, brass(ticks=48, band=1.1))
    # telescope eye on the front
    B("eye", "hull", 0, 0, -9); s.lathe("eye", [(2.2, 0), (2.4, -1), (2.1, -1.4), (2.1, -4.4), (2.7, -4.8), (2.9, -6.2), (2.5, -6.4), (2.3, -5.4)], 14, brass(ticks=24), at=(0, 0, -9), rot=(90, 0, 0)); s.ball("eye", (0, 0, -14), 2.4, eyeball("#58d8ff", slit=(.34, .34)), 14, 9, sq=(1, .6), arc=(180, 540))
    for i in range(6): a = i * 60; n = f"iris{i}"; q = rotm(0, 0, a) @ np.array([0, -2.55, 0]) + (0, 0, -15.5); B(n, "eye", *q); s.quad4(n, *(rotm(0, 0, a) @ np.array(p, float) + (0, 0, -15.5 - .05 * i) for p in ((-1.6, -2.7, 0), (1.6, -2.7, 0), (.5, -1.5, 0), (-.9, -1.4, 0))), brass("#a87a3a", "#4a3010"), key="iris")
    # three gimbal rings, carrying planets
    B("ringA", "hull", *C); B("ringB", "hull", *C); B("ringC", "hull", *C); sec = lambda w, h: [(w, -h), (w, h), (-w, h), (-w, -h)]
    s.torus("ringA", C, 24, sec(.6, 1.5), 48, brass(ticks=120, runes="#ffe870", band=3), rot=(0, 0, 0)); s.torus("ringA", C, 25, sec(.35, .5), 48, brass("#7a5a3a", "#3a2414"))
    s.torus("ringB", C, 19.4, sec(.55, 1.3), 40, brass("#9aa4b0", "#4a525e", ticks=96, runes="#7fd8ff", band=2.6, patina=.05), rot=(90, 0, 0)); s.torus("ringC", C, 15, sec(.5, 1.1), 32, brass(ticks=72, runes="#d89aff", band=2.2), rot=(90, 90, 0))
    for x in (-1, 1): s.lathe("ringB", [(.1, -1.2), (1, -.9), (1.2, 0), (1, .9), (.1, 1.2)], 8, br, at=(x * 21.7, 0, 0), rot=(0, 0, 90), key="pin"); s.tube("ringB", [(x * 20, 0, 0), (x * 23.6, 0, 0)], .5, br, n=6, key="pinr"); s.tube("ringC", [(0, x * 15.4, 0), (0, x * 19, 0)], .45, br, n=6, key="pinc")
    def planet(b, c, r, mat, ring=None): s.ball(b, c, r, mat, 12, 8); s.lathe(b, [(r * .5, -r * 1.2), (r * .4, -r * .9)], 8, br, at=c, key=("pcap", b)); ring and s.torus(b, c, r * 1.65, [(r * .35, -.08), (r * .35, .08), (-r * .3, .08), (-r * .3, -.08)], 18, ring, rot=(24, 0, 14))
    q = lambda R, a: (sin(math.radians(a)) * R, 0, -cos(math.radians(a)) * R)
    B("planA", "ringA", *q(24, 40)); planet("planA", q(24, 40), 3.6, planetmat("#e0a860", "#8a4a2a", 9), brass("#e8d0a0", "#8a6a4a", ticks=60)); B("planB", "ringA", *q(24, 200)); planet("planB", q(24, 200), 2.7, planetmat("#58b8a0", "#1d5a68", 4)); B("planC", "ringA", *q(24, 300)); planet("planC", q(24, 300), 1.9, planetmat("#d85a48", "#6a1f2a", 3))
    B("planD", "ringB", 13.7, -13.7, 0); planet("planD", (13.7, -13.7, 0), 2.2, crystal("#ffffff", "#9fd8ff", "#4a7ad0", k=.6)); B("planE", "ringC", 0, 10.6, 10.6); planet("planE", (0, 10.6, 10.6), 1.7, planetmat("#d8d4c8", "#7a766c", 6))
    # sun and moon finial, pendulum
    B("sun", "hull", 0, -10.6, 0); s.tube("sun", [(0, -9.2, 0), (0, -28, 0)], .6, br, n=8); s.lathe("sun", [(1.6, 0), (1, -1.2), (1.9, -2.2), (.7, -3.4)], 10, br, at=(0, -9.4, 0)); s.ball("sun", (0, -30.6, 0), 2.6, ember("#fff6c0", "#ffc93c", "#c06a10"), 12, 8, ao=False)
    for i in range(12): d = rotm(0, 0, i * 30) @ np.array([0, -1., 0]); L = 6.2 if i % 2 == 0 else 4.8; sd = np.array([d[1], -d[0], 0]); c = np.array([0, -30.6, 0]); s.quad4("sun", c + d * 2.7 + sd * .8, c + d * 2.7 - sd * .8, c + d * L, c + d * L, br, key=("ray", i % 2))
    s.torus("sun", (0, -24.6, 0), 3.0, [(.6, -.3), (.6, .3), (-.5, .3), (-.5, -.3)], 14, brass("#b8c0cc", "#5a6270", patina=0), rot=(90, 0, 0), arc=(110, 430))
    pb = [B(f"pend{i}", "hull" if i == 0 else f"pend{i-1}", 0, 10 + i * 4, 0) for i in range(4)]; [s.torus(pb[i], (0, 12 + i * 4, 0), 1.0, [(.35, 0), (0, .35), (-.35, 0), (0, -.35)], 8, br, rot=(90, i * 90, 0), key="link") for i in range(3)]; s.lathe("pend3", [(.2, -2), (1, -1), (3, 1.4), (3.4, 3.4), (2.2, 5.4), (.05, 9)], 12, brass(ticks=24, runes="#7fd8ff"), at=(0, 24, 0)); s.torus("pend3", (0, 27, 0), 3.4, [(.4, -.3), (.4, .3), (-.2, 0)], 12, glowing("#7fd8ff", .8), ao=False); s.chain(pb, .08, .93, .7, .4)
    return s
def planetmat(a, b, bands):
    a, b = hx(a), hx(b)
    def f(c): w = fbm(c.P, .7, 4, 4); return mix(b, a, sat(.5 + .5 * np.sin(c.v * bands * 3.1 + w * 6))) * (.8 + .4 * w)[..., None]
    return f


# ================================================================ Shikigami, the paper regent
def paper_regent():
    s = Boss("paper_regent", (256, 256)); B = s.bone; B("hull", "root", 0, 8, 0); B("court", "hull", 0, 8, 0); B("crane", "hull", 0, 8, 0)
    white, green, red_, gold = washi("#f3ead6"), washi("#2f6b5a", seigaiha, "#8fc4a4", 6, hem="#e2b64c"), washi("#b8382e", asanoha, "#e88a5a", 6, hem="#e2b64c"), washi("#dcae46", crease=1.4); black = washi("#23202a"); wh2 = washi("#efe4cc", yagasuri, "#d88a6a", 5, hem="#b8382e")
    # ---- the courtier: nested pleated paper cones
    s.form = 1
    sk = [B("skirt0", "court", 0, 6, 0), B("skirt1", "skirt0", 0, 12, 0), B("skirt2", "skirt1", 0, 18, 0)]
    def cone(prof, mat, star, n, arc=(0, 360), turn=0): T = [p[1] for p in prof]; ln = np.concatenate([[0], np.cumsum([math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(prof, prof[1:])])]); ln = ln / ln[-1]; s.lathe(lambda u, v: "court" if np.interp(v, ln, T) < 5 else sk[min(2, int(np.searchsorted([12, 18], np.interp(v, ln, T) - .01)))], prof, n, mat, star=star, arc=arc, smooth="", sq=(1, .86), turn=turn)
    cone([(4, 3), (6.4, 9), (9.6, 16), (13.4, 24)], wh2, .16, 32); cone([(4.3, 2.4), (6.8, 8), (9.8, 14.4), (12.4, 20)], red_, .16, 28, (18, 342)); cone([(4.6, 1.8), (7.2, 7), (9.6, 12), (11.6, 16.4)], green, .16, 24, (34, 326))
    s.lathe("court", [(1.6, -6.4), (4.6, -4.8), (5.2, -1.4), (4.6, 2.4)], 10, green, sq=(1, .7), smooth=""); s.lathe("court", [(4.9, -.4), (5.1, 1.2), (4.8, 3)], 10, gold, sq=(1, .74), smooth="")
    for i, (m, w) in enumerate(((white, 0), (red_, .8), (green, 1.7))):  # crossed collars
        for x in (-1, 1): z = -3.4 - .12 * i; s.quad4("court", (x * (1.0 + w), -7 + w * .3, -1.4), (x * (2.2 + w), -6.6 + w * .4, -1.4), (x * (-.6 + w), .4, z - .5), (x * (-1.6 + w), .4, z - .5), m, key=("col", i))
    for x in (-1, 1):  # stiff folded shoulder wings
        for i in range(3): s.quad4("court", (x * 3.4, -5.4 - i * .3, 2 - i * 1.6), (x * (9.6 - i), -8.6 - i * 1.2, 2.6 - i * 1.6), (x * (8.6 - i), -4.4 - i, 1.4 - i * 1.6), (x * 4, -2.6, 1 - i * 1.6), (gold, red_, green)[i], key=("wingf", i))
    # head: folded mask with a sharp nose, tall cap, side papers
    B("head", "court", 0, -6.4, 0); f0 = dict(crease=0); mk = washi("#fbf5e6", crease=.5); H = lambda x, y, z: (x, y - 6.4, z)
    for x in (-1, 1):
        s.quad4("head", H(0, -7.4, -2.9), H(x * 3.4, -6.8, -1.2), H(x * 3.5, -3.6, -1.6), H(0, -4.6, -4.3), mk, ref=(0, -10, 2), key="mka"); s.quad4("head", H(0, -4.6, -4.3), H(x * 3.5, -3.6, -1.6), H(x * 2.2, -.4, -1.9), H(0, -1.2, -6.4), papereye(x), ref=(0, -10, 2)); s.quad4("head", H(0, -1.2, -6.4), H(x * 2.2, -.4, -1.9), H(0, 1.6, -2.4), H(0, 1.6, -2.4), mk, ref=(0, -9, 2), key="mkc")
        s.quad4("head", H(x * 3.4, -6.8, -1.2), H(x * 3.0, -6.6, 3), H(x * 3.0, -.6, 3), H(x * 3.5, -3.6, -1.6), white, ref=(0, -10, 0), key="mkd"); s.quad4("head", H(x * 3.5, -3.6, -1.6), H(x * 3.0, -.6, 3), H(x * 2.2, -.4, -1.9), H(x * 2.2, -.4, -1.9), white, ref=(0, -10, 0), key="mke")
        n = "side" + "RL"[x > 0]; B(n, "head", x * 3.6, -12, 0); [s.quad4(n, (x * (3.6 + (k % 2) * .5), -12 + k * 3, -1.2 + (k % 2) * .4), (x * (3.6 + (k % 2) * .5), -12 + k * 3, 1.2 + (k % 2) * .4), (x * (3.6 + ((k + 1) % 2) * .5), -9 + k * 3, 1.2 + ((k + 1) % 2) * .4), (x * (3.6 + ((k + 1) % 2) * .5), -9 + k * 3, -1.2 + ((k + 1) % 2) * .4), white, key="shd") for k in range(4)]; s.chain([n], .16, .84, 1.4)
    s.quad4("head", H(-3, -6.6, 3), H(3, -6.6, 3), H(3, -.6, 3), H(-3, -.6, 3), white, ref=(0, -10, 0)); hat = [(-3.9, -7, -1.9), (3.9, -7, -1.9), (3.7, -7, 3.6), (-3.7, -7, 3.6)]; tp = [(-1.6, -15.4, .4), (1.6, -15.4, .4), (1.4, -14.8, 3.6), (-1.4, -14.8, 3.6)]
    for i in range(4): j = (i + 1) % 4; s.quad4("head", H(*tp[i]), H(*tp[j]), H(*hat[j]), H(*hat[i]), black, ref=(0, -17, 1), key=("hat", i % 2))
    s.quad4("head", *(H(*p) for p in (tp[0], tp[1], tp[2], tp[3])), black); s.box("head", H(0, -7.3, .8), (8.4, 1, 6.2), gold, rot=(-4, 0, 0)); [s.quad4("head", H(0, -8.4, -2.4), H(x * 1.6, -9.6, -2.3), H(x * 6.6, -15.6, -1.4), H(x * 2.6, -7.4, -2.5), gold, key="horn") for x in (-1, 1)]; s.box("head", H(0, -9.2, -2.3), (2, 2, .6), glowing("#ff7a5a", .9), rot=(0, 0, 45), ao=False)
    # arms: huge box-pleated sleeves, the right hand holds the war fan
    for x, n in ((-1, "R"), (1, "L")):
        S, E_, W = np.array([x * 4.8, -3.8, 0]), np.array([x * 9.4, 1.4, .2]), np.array([x * 11, 4.4, -4.6]); B("arm" + n, "court", *S); B("fore" + n, "arm" + n, *E_); B("hand" + n, "fore" + n, *W); s.tube("arm" + n, [S, E_], [2.2, 2.4], green, n=6, smooth="", cap=False, key="ua"); s.tube("fore" + n, [E_ + (0, 0, .4), W], [2.4, 3.6], green, n=6, smooth="", cap=False, key="fa"); s.tube("fore" + n, [E_, W + (0, 0, -.5)], [2.0, 3.0], red_, n=6, smooth="", cap=False, key="fb")
        m = "slv" + n; B(m, "fore" + n, *((E_ + W) / 2 + (0, 2, 0))); [s.quad4(m, tuple(E_ + (x * (.3 + k * .5), 1.6, .4 + k * .3)), tuple(W + (x * (.3 + k * .5), 2.6, -.4 + k * .3)), tuple(W + (x * (.9 + k * .5), 12.5 - k * 2, .8 + k * .3)), tuple(E_ + (x * (.7 + k * .5), 10.5 - k * 2, 2 + k * .3)), (wh2, red_, green)[k], key=("sl", k)) for k in range(3)]; s.chain([m], .15, .85, 1.2)
        s.tube("hand" + n, [W + (0, 0, 1), W + (0, .2, -1.4), W + (0, .4, -3)], [.9, 1.1, .3], mk, n=4, smooth="", key="palm")
    F = np.array([-11, 4.8, -7.0])
    for i in range(9): n = f"fan{i}"; B(n, "handR", *F); s.quad4(n, F + (-.3, -.3, 0), F + (.3, -.3, 0), F + (1.55, -14.5, .16 * (i % 2)), F + (-1.55, -14.5, -.16 * (1 - i % 2)), fanmat(i), key=None, ao=False); s.tube(n, [F + (0, .6, .1), F + (0, -13.8, .1)], [.18, .12], black, n=4, key="rib")
    s.ball("handR", F, .6, brass(patina=0), 8, 5); [s.tube("handR", [F, F + (k * .5, 3.5, .5), F + (k * .7, 7, .2)], [.15, .2, .3], rope("#d84a3a", "#7a1c1c"), n=4, key="tas") for k in (-1, 1)]
    # three little cranes that circle it
    s.form = 0
    B("flock", "hull", 0, 4, 0)
    for i in range(3):
        a = 2 * pi * i / 3; c = np.array([sin(a) * 15, 0, -cos(a) * 15]); n = f"mini{i}"; B(n, "flock", *c); R = rotm(0, -math.degrees(a) - 90, 0); g = lambda *p, c=c, R=R: R @ np.array(p, float) + c; B(n + "L", n, *g(.3, 0, 0)); B(n + "R", n, *g(-.3, 0, 0)); mt = (white, red_, gold)[i]
        for x in (-1, 1): s.quad4(n, g(0, -.9, -1.6), g(x * .7, .3, 0), g(0, -.9, 1.8), g(0, 1.0, 0), mt, key=("mb", i)); s.quad4(n + "RL"[x > 0], g(x * .3, 0, -1.1), g(x * 4.4, -1.6, .2), g(x * 4.4, -1.6, .2), g(x * .3, 0, 1.2), mt, key=("mw", i))
        s.quad4(n, g(0, -.6, -1.4), g(0, -3.4, -3.2), g(0, -3.0, -4.4), g(0, .2, -.8), mt); s.quad4(n, g(0, -.6, 1.4), g(0, -2.6, 4), g(0, -2.0, 4), g(0, .2, .8), mt)
    # ---- the crane it refolds into
    s.form = 2
    cw, ce = washi("#f7f0df", gold=.12), washi("#f7f0df", seigaiha, "#c8503c", 7, hem="#b8382e"); K = lambda *p: tuple(np.array(p, float) + (0, 8, 0))
    for x in (-1, 1):
        s.quad4("crane", K(0, -4.6, -6), K(x * 5, -1, 0), K(0, 4.4, 1), K(0, 2, -5), cw, ref=(0, 8, 0), key="cb1"); s.quad4("crane", K(0, -4.6, -6), K(0, -5.4, 4), K(x * 4, -1.4, 7), K(x * 5, -1, 0), cw, ref=(0, 8, 0), key="cb2"); s.quad4("crane", K(x * 5, -1, 0), K(x * 4, -1.4, 7), K(0, 2, 9), K(0, 4.4, 1), cw, ref=(0, 8, 0), key="cb3")
    np_ = [K(0, -2.4, -5), K(0, -7, -10), K(0, -13, -12.6), K(0, -19, -12.4), K(0, -23, -13.6)]; nb = [B(f"neck{i}", "crane" if i == 0 else f"neck{i-1}", *np_[i]) for i in range(5)]; s.tube([*nb], np_, [2.8, 2.0, 1.5, 1.25, 1.3], cw, n=4, smooth="", cap=False); hd = "neck4"
    for x in (-1, 1): s.quad4(hd, K(0, -25.6, -12.4), K(x * 1.6, -23.4, -13), K(0, -22.4, -18), K(0, -24.4, -17), craneeye(), ref=K(0, -23.4, -13)); s.quad4(hd, K(0, -24.4, -17), K(x * .6, -23.2, -17), K(0, -21.4, -25.5), K(0, -21.4, -25.5), black, key="beak"); s.quad4(hd, K(0, -25.6, -12.4), K(x * 1.2, -24.6, -12), K(x * 2.4, -27.4, -7), K(0, -26.4, -9), red_, key="crest"); s.quad4(hd, K(x * 1.6, -23.4, -13), K(0, -21.8, -12.6), K(0, -22.4, -18), K(0, -22.4, -18), cw, key="chin")
    for x, n in ((1, "L"), (-1, "R")):  # wings: accordion of panels on three bones each
        p = "crane"
        for i in range(3): p = B(f"cw{n}{i}", p, *K(x * (4 + i * 11), -2.4 - i * .8, 0))
        for j in range(12):
            for lay in range(2 if j < 9 else 1):
                t0, t1 = j / 12, (j + 1) / 12; X = lambda t: 4 + t * 33; bn = lambda t: f"cw{n}{min(2, int((t * 33 + .01) / 11))}"; Y = lambda q, e: -2.4 - .8 * (X(q) - 4) / 11 + (.55 if e % 2 else -.55); Z0 = lambda t: -7 + 9 * t ** 1.6; Z1 = lambda t: (10 + 7 * sin(t * 2.6)) * (1 - .25 * lay) + lay * -4
                m = (ce, red_)[lay]; yy = .5 * lay; s.quad4([bn(t0), bn(max(0, t1 - .02)), bn(max(0, t1 - .02)), bn(t0)], K(x * X(t0), Y(t0, j) - yy, Z0(t0)), K(x * X(t1), Y(t1, j + 1) - yy, Z0(t1)), K(x * X(t1), Y(t1, j + 1) - yy + .4, Z1(t1) + (1.6 if j % 2 else 0)), K(x * X(t0), Y(t0, j) - yy + .4, Z1(t0) + (0 if j % 2 else 1.6)), m)
    for i in range(7): a = (i - 3) * 13; n = f"ctail{i}"; B(n, "crane", *K(0, 0, 8)); R = rotm(-8, a, 0); g = lambda *p, R=R: K(*(R @ np.array(p, float) + (0, 0, 8))); s.quad4(n, g(-.6, 0, 0), g(.6, .3 * (i % 2), 0), g(2.0, .4 * (i % 2), 21 - abs(i - 3)), g(-2.0, -.2, 21 - abs(i - 3)), (ce, red_)[i % 2], key=("ct", i % 2))
    for x, n in ((1, "L"), (-1, "R")): B("cleg" + n, "crane", *K(x * 1.8, 3, 3)); s.tube("cleg" + n, [K(x * 1.8, 3, 3), K(x * 2, 7, 10), K(x * 2, 8, 20)], [.8, .4, .3], black, n=4, smooth="", key="cl"); [s.quad4("cleg" + n, K(x * 2, 8, 19), K(x * 2 + k, 8.2, 24), K(x * 2 + k * .4, 8.4, 24.5), K(x * 2, 8.2, 20), black, key="toe") for k in (-1.6, 0.2, 1.6)]; s.chain(["cleg" + n], .16, .86, 1.0)
    return s
def papereye(sg):
    m = washi("#fbf5e6", crease=.3)
    def f(c):  # ink-brushed eye, glowing slit
        rgb = m(c); u, v = c.u, c.v; w = v - (.36 - .28 * (u - .45)); q = np.hypot((u - .55) / .3, w / .16); rgb = mix(rgb, hx("#1a1620"), 1 - step(.8, 1.05, q)); z = (1 - step(.5, .75, np.hypot((u - .55) / .3, w / .1))); g = hx("#ff6a48") * z[..., None]; b = np.hypot((u - .55) / .4, (v - .06 + .2 * (u - .5)) / .06); rgb = mix(rgb, hx("#1a1620"), (1 - step(.7, 1.1, b))); return mix(rgb, hx("#ff6a48"), z), g, None
    return f
def craneeye():
    m = washi("#f7f0df", crease=.4)
    def f(c): q = np.hypot((c.u - .42) / .16, (c.v - .42) / .2); z = 1 - step(.5, .7, q); rgb = mix(m(c), hx("#1a1620"), 1 - step(.85, 1.05, q)); return mix(rgb, hx("#ff6a48"), z), hx("#ff6a48") * z[..., None], None
    return f
def fanmat(i):  # one picture over nine blades: a red sun over gold clouds
    def f(c):
        a = (i - 4 + c.u - .5) / 4.5; r = 1 - c.v; fold = .82 + .18 * (c.u < .5); rgb = np.ones(c.U.shape + (3,)) * hx("#f4e6c4"); rgb = mix(rgb, hx("#c8342a"), 1 - step(.27, .285, np.hypot(a * .95, r - .62))); cl = step(.52, .56, fbm(np.stack([a * 5, r * 11, a * 0], -1), 1, 5, 3) - .25 * np.abs(r - .4)); rgb = mix(rgb, hx("#ddae46"), cl * .95); rgb = np.where((r > .955)[..., None], hx("#b8382e"), rgb); rgb = np.where((r < .28)[..., None], hx("#2a2430"), rgb); return rgb * np.asarray(fold)[..., None], None, None
    return f


def relics():  # the weapons the bosses leave behind; only their icons are used
    s = Boss("relics", (128, 256)); B = s.bone; [B(n, "root", 0, 0, 0) for n in ("tollhammer", "fire_tongs", "loom_needle", "lantern_pole", "star_ring", "crane_fan")]; go = brass(patina=.05); wd = wood("#8a4a2c", "#3a1c10", 1)
    s.form = 0; s.tube("tollhammer", [(0, 22, 0), (0, -14, 0)], 1.3, wd, n=8); s.lathe("tollhammer", [(.1, -10), (4.6, -9.6), (5.2, -8), (5.2, 8), (4.6, 9.6), (.1, 10)], 14, wood("#a8663a", "#54301a", 1), at=(0, -13, 0), rot=(0, 0, 90), smooth="uv")
    for x in (-6, 0, 6): s.torus("tollhammer", (x, -13, 0), 5.2, [(.8, 0), (0, .9), (-.8, 0), (0, -.9)], 14, bronze(patina=.3), rot=(0, 0, 90))
    s.torus("tollhammer", (0, 20, 0), 1.6, [(.6, 0), (0, .7), (-.6, 0), (0, -.7)], 10, go); s.quad4("tollhammer", (2, -8, -5), (6, -7, -5), (7, 4, -5), (3, 2, -5), washi("#fbf5e6"))
    s.form = 1; iron = plain("#4a4648", .3, .8, hi=.5)
    for x in (1, -1): s.tube("fire_tongs", [(x * .6, 22, 0), (x * 3.4, 8, 0), (x * 3.2, -8, 0), (x * 2.2, -17, 0)], [1.3, 1.3, 1.2, .7], iron, n=6)
    s.torus("fire_tongs", (0, 21, 0), 2.6, [(.9, 0), (0, .9), (-.9, 0), (0, -.9)], 12, go, rot=(90, 0, 0)); s.ball("fire_tongs", (0, -19, 0), 4.6, ember(k=1.3), 10, 7, ao=False); s.box("fire_tongs", (0, 6, 0), (8, 1.6, 2), go)
    s.form = 2; s.tube("loom_needle", [(0, 20, 0), (0, 8, 0), (0, -16, 0), (0, -26, 0)], [1.6, 2.2, 1.6, .02], go, n=8, smooth="uv"); s.torus("loom_needle", (0, 21, 0), 3.2, [(1, 0), (0, .8), (-1, 0), (0, -.8)], 14, go, rot=(90, 0, 0)); s.lathe("loom_needle", [(4, -4), (4, -3.4), (2.6, -3), (3.6, 0), (2.6, 3), (4, 3.4), (4, 4)], 12, thread("#d8344a", .25), at=(0, 8, 0), smooth="uv")
    s.tube("loom_needle", [(2.6, 10, -2), (7, 14, -2), (6, 20, -1), (10, 25, 0)], .7, thread("#d8344a", .5), n=5)
    s.form = 3; s.tube("lantern_pole", [(0, 24, 0), (0, -8, 0), (2, -16, 0), (7, -20, 0), (12, -18, 0)], [1.4, 1.3, 1.2, 1, .7], wd, n=7); s.lathe("lantern_pole", [(2.6, -6.4), (5.4, -4), (6, 0), (5.4, 4), (2.6, 6.4)], 14, lantern_paper("#fff0b8", "#ff9a30", 1.2), at=(12, -7, 0), smooth="uv", ao=False)
    for y, r in ((-13.6, 3.4), (-.4, 3)): s.lathe("lantern_pole", [(.1, -.8), (r, -.6), (r + .8, .6), (.1, .9)], 12, go, at=(12, y, 0))
    s.form = 4; s.torus("star_ring", (0, -8, 0), 13, [(1.6, 0), (0, 1.2), (-1.6, 0), (0, -1.2)], 28, go, rot=(90, 0, 0)); s.torus("star_ring", (0, -8, 0), 9, [(1, 0), (0, .8), (-1, 0), (0, -.8)], 24, plain("#c8ccd8", .2, .7, hi=.4), rot=(60, 40, 0)); s.ball("star_ring", (0, -8, 0), 4.6, crystal(), 12, 8, ao=False); s.tube("star_ring", [(0, 6, 0), (0, 24, 0)], [1.6, 1.4], wd, n=8)
    for a in range(8): s.tube("star_ring", [(cos(a * pi / 4) * 13.5, -8 + sin(a * pi / 4) * 13.5, 0), (cos(a * pi / 4) * 18, -8 + sin(a * pi / 4) * 18, 0)], [1.2, .02], go, n=5)
    s.form = 5
    for i in range(9):
        a0, a1 = [math.radians(-90 + (i - 4.5 + k) * 15) for k in (0, 1)]; z = -.2 * (i % 2); P = lambda a, r: (cos(a) * r, 18 + sin(a) * r, z); s.quad4("crane_fan", P(a0, 15), P(a1, 15), P(a1, 38), P(a0, 38), fanmat(i)); s.tube("crane_fan", [P((a0 + a1) / 2, 0), P((a0 + a1) / 2, 37)], .55, go, n=4)
    s.ball("crane_fan", (0, 18, -1), 2, go, 8, 6); s.tube("crane_fan", [(0, 19, -1), (-3, 25, -1), (-1, 31, -1)], .7, thread("#d8344a", .3), n=5)
    return s


# item pictures cut out of the meshes: item id -> (bones, yaw, pitch, roll)
def tree(b, *roots):
    out = set(roots)
    for n, (p, _) in b.bones.items():
        if p in out: out.add(n)
    return out
ICONS = dict(
    bell_warden=dict(bell_warden_horn=(("lamp0",), 30, 10, 0), bell_warden_fang=(("striker",), 60, 10, 35), bell_warden_guts=(("clapper",), 20, 10, 0), bell_warden_spawn_egg=(("head", "jaw"), 0, 4, 0)),
    kiln_crab=dict(kiln_crab_horn=(("clawR", "pinchR"), 90, 20, 0), kiln_crab_fang=(("hang0",), 20, 10, 0), kiln_crab_guts=(("eyeL",), 0, 5, 0), kiln_crab_spawn_egg=(("head", "eyeL", "eyeR", "stalkL", "stalkR", "mandL", "mandR"), 0, 8, 0)),
    loom_shade=dict(loom_shade_horn=(("shuttle0",), 40, 35, 25), loom_shade_fang=(("spool0",), 20, 15, 40), loom_shade_guts=(("cogL",), 90, 5, 0), loom_shade_spawn_egg=(("head", *(f"lock{i}0" for i in range(5))), 0, 5, 0)),
    lantern_ray=dict(lantern_ray_horn=(("lamp",), 0, 8, 0), lantern_ray_fang=(("tail4", "tail5", "tail6"), 90, 0, 0), lantern_ray_guts=(("back0",), 20, 12, 0), lantern_ray_spawn_egg=(("hull", "jaw", "hornL0", "hornL1", "hornL2", "hornR0", "hornR1", "hornR2"), 0, 6, 0)),
    storm_orrery=dict(storm_orrery_horn=(("sun",), 0, 5, 0), storm_orrery_fang=(("planA", "planB"), 30, 20, 0), storm_orrery_guts=(("core",), 25, 15, 0), storm_orrery_spawn_egg=(("shell", "eye", *(f"iris{i}" for i in range(6)), *(f"petal{h}{i}" for h in "UD" for i in range(4))), 0, 5, 0)),
    paper_regent=dict(paper_regent_horn=(("mini0", "mini0L", "mini0R"), 50, 30, 0), paper_regent_fang=(("sideR",), 90, 0, 20), paper_regent_guts=(("neck4", "neck3"), 90, 0, 0), paper_regent_spawn_egg=(("head", "sideL", "sideR"), 0, 4, 0)),
    relics={n: ((n,), 0 if n == "crane_fan" else 18, 0, 45) for n in ("tollhammer", "fire_tongs", "loom_needle", "lantern_pole", "star_ring", "crane_fan")})
EGG = dict(bell_warden="#7d8c84", kiln_crab="#b3633c", loom_shade="#27305e", lantern_ray="#2d6f94", storm_orrery="#27337e", paper_regent="#b8382e")
def cut(b, bones, yaw, pitch, roll, n):
    miss = set(bones) - set(b.bones); assert not miss, (b.id, miss); a = np.asarray(b.render(900, yaw, pitch, bg=(1., 0., 1.), hide=set(b.bones) - set(bones), extra={x: (0, 0, roll) for x in bones if b.bones[x][0] not in bones} if roll else None)).astype(float) / 255
    k = ~((a[..., 0] > .99) & (a[..., 1] < .01) & (a[..., 2] > .99)); ys, xs = np.where(k); y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1; L = max(y1 - y0, x1 - x0); q = np.zeros((L, L, 4)); oy, ox = (L - y1 + y0) // 2, (L - x1 + x0) // 2
    q[oy:oy + y1 - y0, ox:ox + x1 - x0] = np.dstack([a * k[..., None], k])[y0:y1, x0:x1]; im = np.stack([np.asarray(Image.fromarray(q[..., c].astype(np.float32)).resize((n - 2, n - 2), Image.BOX)) for c in range(4)], -1); m = im[..., 3] > .4; o = np.zeros((n, n, 4))
    o[1:-1, 1:-1][m] = np.c_[sat(im[m][:, :3] / im[m][:, 3:] * 1.12), np.ones(m.sum())]; M = o[..., 3] > 0; near = np.zeros((n, n, 4))
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)): near = np.maximum(near, np.roll(o, (dy, dx), (0, 1)))
    e = ~M & (near[..., 3] > 0); o[e] = np.c_[near[e][:, :3] * .28, np.ones(e.sum())]; return Image.fromarray((o * 255).astype(np.uint8), "RGBA")
def icons(sid, b):
    for item, (bones, *v) in ICONS.get(sid, {}).items():
        egg = item.endswith("_spawn_egg"); im = cut(b, tuple(tree(b, *bones)) if not egg and sid != "lantern_ray" else bones, *v, 24 if egg else 32)
        if egg:
            c = hx(EGG[sid]); Y, X = np.mgrid[0:32, 0:32] + .5; r = np.hypot((X - 16) / 14.5, (Y - 16.4) / np.where(Y < 17, 15.6, 14.2)); sh = np.clip(1.25 - .5 * np.hypot(X - 11, Y - 10) / 16, .5, 1.3); q = np.dstack([np.where(r[..., None] < .92, sat(c * sh[..., None]), c * .3), r < 1]); base = Image.fromarray((q * 255).astype(np.uint8), "RGBA"); base.alpha_composite(im, (4, 5)); im = base
        im.save(f"{OUT}/textures/item/{item}.png")


def props():  # what the bosses throw, drop and grow: every prop stands on y = 0 of its own bone
    s = Boss("props", (128, 128)); B = s.bone; [B(n, "root", 0, 0, 0) for n in ("pot", "bloom", "spike", "needle", "feather", "blade")]; rs = np.random.RandomState(5)
    clay = glaze("#a85c34", "#5e2c16"); s.form = 0
    s.lathe("pot", [(3, 7), (5.6, 4.6), (7, .5), (6.4, -3.4), (3.6, -5.8), (3.2, -7), (4.4, -8.2)], 14, clay, smooth="uv"); s.lathe("pot", [(4.4, -8.2), (3.4, -8), (2.6, -6.4), (.1, -5.8)], 14, ember(k=1.2), smooth="uv", ao=False)
    for a in range(3): s.torus("pot", (0, -.6, 0), 7.1, [(.55, 0), (0, .55), (-.55, 0), (0, -.55)], 14, rope(), rot=(8 * (a - 1), 0, 6 * (a - 1))) if a != 1 else None
    s.form = 1; ice = crystal(a="#f4ffff", b="#7ad4ff", d="#2a62b8", k=.55)
    for i in range(9):
        a = i * 2.39; t = 0 if i == 0 else .35 + .12 * (i % 3); L = 26 if i == 0 else 13 + rs.rand() * 8; d = np.array([cos(a) * sin(t), -cos(t), sin(a) * sin(t)]); o = np.array([cos(a), 0, sin(a)]) * (0 if i == 0 else 5 + (i % 3) * 2.4); w = 3.0 if i == 0 else 1.5 + rs.rand() * .9
        s.tube("bloom", [o + d * -1, o + d * L * .62, o + d * L], [w, w * .86, .03], ice, n=6, smooth="", ao=False)
    s.form = 2; rock = stone(mossy=.12)
    for i in range(7):
        a = i * 2.39; t = 0 if i == 0 else .4 + .1 * (i % 3); L = 27 if i == 0 else 10 + rs.rand() * 9; d = np.array([cos(a) * sin(t), -cos(t), sin(a) * sin(t)]); o = np.array([cos(a), 0, sin(a)]) * (0 if i == 0 else 5.5); w = 5 if i == 0 else 2.6 + rs.rand() * 1.4
        s.tube("spike", [o - d, o + d * L * .4, o + d * L * .8, o + d * L], [w, w * .74, w * .34, .05], rock, n=6, smooth="", key=("sp", i))
    s.form = 3; go = brass(patina=.02); s.tube("needle", [(0, 2, 0), (0, -5, 0), (0, -26, 0), (0, -34, 0)], [1.5, 1.7, 1.1, .02], go, n=8, smooth="uv"); s.torus("needle", (0, 4.6, 0), 2.6, [(.6, 0), (0, .5), (-.6, 0), (0, -.5)], 12, go, rot=(90, 0, 0)); s.tube("needle", [(0, 7, 0), (1.6, 11, 1), (-.6, 16, 2.2), (1, 21, 1.4)], .35, thread("#d8344a", .4), n=5)
    s.form = 4; w = washi("#fbf5e6", yagasuri, "#c8485a", 5, hem="#e2b64c")
    for x in (1, -1): s.sheet("feather", lambda u, v, x=x: np.stack([x * np.asarray(u) * 3.6 * np.sin(np.clip(np.asarray(v), 0, 1) ** .7 * pi) ** .8, -1 - np.asarray(v) * 21, .9 * np.asarray(u) - 3.2 * (np.asarray(v) - .3) ** 2], -1), 3, 8, 3.6, 21, w)
    s.tube("feather", [(0, 3, 0), (0, -8, -.2), (0, -21, -1.6)], [.32, .3, .05], brass(patina=.02), n=5)
    s.form = 5
    for k in range(2):  # a folded paper shuriken: four blades, gold rims
        for i in range(4): R = rotm(0, i * 90 + k * 45, 0); q = lambda *p: tuple(R @ np.array(p, float)); s.quad4("blade", q(0, -.4 + k * .5, 0), q(2.6, -.9 + k * .5, 2.2), q(9.5 - k * 3, 0, .4), q(2.6, .3 + k * .5, -1.6), washi(("#fbf5e6", "#b8382e")[k], hem="#e2b64c"), key=("bl", k))
    return s


# ================================================================ animation clips. Units: degrees, model units, ticks.
# +rx leans / looks forward-down, +ry turns the front to the creature's right, +rz tips the top to its left. Foot tracks move the IK target.
def osc(T, x=(0, 0), y=(0, 0), z=(0, 0), base=(0, 0, 0), n=16, k=1):  # one seamless period; every axis is (amplitude, phase in turns)
    return [(T * i / n, *(b + a * sin(2 * pi * (k * i / n - ph)) for b, (a, ph) in zip(base, (x, y, z))), "lin") for i in range(n + 1)]
def flat(*v): return [(0, *v)]


def clips_bell(s):
    c = s.clip; feet = ("FR", "FL", "BR", "BL")
    c("idle", 80, True, hull_p=osc(80, y=(.35, 0)), hull_r=osc(80, x=(.8, .2), z=(1.1, 0)), roof_r=osc(80, z=(.6, .55)), roof2_r=osc(80, z=(.8, .6)), jaw_r=osc(80, x=(2, .1), base=(2, 0, 0)), head_r=osc(80, x=(2, .4)))
    c("idle2", 50, True, hull_p=osc(50, y=(.7, 0), base=(0, 1.2, 0)), hull_r=osc(50, x=(1.6, .2), z=(2.4, 0), base=(4, 0, 0)), roof_r=osc(50, z=(1.8, .55), x=(1.2, .3)), roof2_r=osc(50, z=(2.6, .6)), jaw_r=osc(50, x=(5, .1), base=(12, 0, 0)), head_r=osc(50, x=(3, .4)))
    c("intro", 70, hull_p=[(0, 0, 13, 0), (14, 0, 13, 0), (34, 0, -1.5, 0, "io"), (44, 0, .8, 0), (54, 0, 0, 0)], hull_r=[(0, 14, 0, 0), (14, 14, 0, 0), (22, 10, 0, 5), (30, 4, 0, -4), (40, -5, 0, 0), (54, 0, 0, 0)], head_r=[(0, 38, 0, 0), (30, 30, 0, 0), (40, -14, 0, 0, "over"), (58, 0, 0, 0)], jaw_r=[(0, 0, 0, 0), (38, 0, 0, 0), (44, 30, 0, 0, "over"), (60, 26, 0, 0), (68, 0, 0, 0)], roof_p=[(0, 0, 1.5, 0), (34, 0, 1.2, 0), (40, 0, -1.4, 0, "out"), (46, 0, 0, 0, "in")], ropeS_r=[(38, 0, 0, 0), (46, 26, 0, 0), (52, -13, 0, 0, "in"), (60, 6, 0, 0), (70, 0, 0, 0)], bell_r=[(52, 0, 0, 0), (56, -9, 0, 0, "out"), (62, 6, 0, 0), (70, 0, 0, 0)])
    c("stomp", 40, hull_r=[(0, 0, 0, 0), (13, -9, 8, 5), (17, 7, -6, -4, "in"), (24, 5, -4, -3), (40, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (13, 1, -1.5, 2), (17, 0, 2.4, -2, "in"), (22, 0, 1.4, -1), (40, 0, 0, 0)], footFR_p=[(0, 0, 0, 0), (13, -1.5, -14, -5, "out"), (17, -1, 0, -8, "in"), (28, -1, 0, -8), (34, 0, -3, -4), (40, 0, 0, 0)], head_r=[(0, 0, 0, 0), (13, -10, 0, 0), (17, 12, 0, 0, "in"), (40, 0, 0, 0)], jaw_r=[(8, 0, 0, 0), (14, 22, 0, 0), (26, 10, 0, 0), (40, 0, 0, 0)], roof_p=[(17, 0, 0, 0), (19, 0, 1, 0, "out"), (23, 0, -.7, 0), (28, 0, 0, 0)])
    c("rear", 58, hull_r=[(0, 0, 0, 0), (8, 6, 0, 0), (22, -30, 0, 0, "out"), (26, -31, 0, 0), (30, 13, 0, 0, "in"), (38, 8, 0, 0), (58, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (8, 0, 3, 0), (22, 0, -4, 5, "out"), (26, 0, -4, 5), (30, 0, 4, -3, "in"), (38, 0, 2.5, -2), (58, 0, 0, 0)], footFR_p=[(8, 0, 0, 0), (22, 2, -17, -3, "out"), (26, 2, -18, -4), (30, 0, 0, -6, "in"), (46, 0, 0, -6), (52, 0, -2, -3), (58, 0, 0, 0)], footFL_p=[(8, 0, 0, 0), (22, -2, -17, -3, "out"), (26, -2, -18, -4), (30, 0, 0, -6, "in"), (46, 0, 0, -6), (52, 0, -2, -3), (58, 0, 0, 0)], head_r=[(0, 0, 0, 0), (20, 22, 0, 0), (30, -8, 0, 0, "in"), (58, 0, 0, 0)], jaw_r=[(10, 0, 0, 0), (22, 32, 0, 0), (36, 18, 0, 0), (58, 0, 0, 0)], roof_p=[(30, 0, 0, 0), (32, 0, 1.6, 0, "out"), (37, 0, -1.2, 0), (43, 0, 0, 0)], roof2_r=[(30, 0, 0, 0), (33, 7, 0, 0, "out"), (39, -5, 0, 0), (46, 0, 0, 0)])
    sw = [(0, 0, 0, 0), (18, 34, 0, 0, "out"), (26, -15, 0, 0, "in"), (36, 32, 0, 0), (44, -15, 0, 0, "in"), (54, 32, 0, 0), (62, -15, 0, 0, "in"), (72, 9, 0, 0), (84, 0, 0, 0)]; bl = [(0, 0, 0, 0)] + [k for t in (26, 44, 62) for k in ((t, 0, 0, 0), (t + 3, -13, 0, 0, "out"), (t + 9, 8, 0, 0), (t + 14, -3, 0, 0))] + [(84, 0, 0, 0)]
    c("toll", 84, ropeS_r=sw, bell_r=bl, hull_p=[(0, 0, 0, 0), (12, 0, 3, 0), (76, 0, 3, 0), (84, 0, 0, 0)], hull_r=[(0, 0, 0, 0)] + [k for t in (26, 44, 62) for k in ((t - 8, 5, 0, 0), (t, 0, 0, 0, "in"), (t + 2, -6, 0, 0, "out"))] + [(84, 0, 0, 0)], roof_p=[(0, 0, 0, 0)] + [k for t in (26, 44, 62) for k in ((t, 0, 0, 0), (t + 2, 0, -2.2, 0, "out"), (t + 6, 0, .4, 0, "in"), (t + 9, 0, 0, 0))], head_r=[(0, 0, 0, 0), (16, 18, 0, 0), (26, -12, 0, 0, "in"), (70, -10, 0, 0), (84, 0, 0, 0)], jaw_r=[(18, 0, 0, 0), (26, 34, 0, 0, "out"), (70, 30, 0, 0), (82, 0, 0, 0)])
    air = lambda y: [(0, 0, 0, 0), (14, 0, 0, 0), (18, 0, y, 0, "out"), (28, 0, y, 0), (32, 0, 0, 0, "in")]
    c("drop", 62, hull_p=[(0, 0, 0, 0), (12, 0, 9, 0, "out"), (15, 0, -5, 0, "in"), (28, 0, -2, 0), (32, 0, 8, 0, "in"), (36, 0, 10, 0), (52, 0, 5, 0), (62, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (12, 7, 0, 0), (18, -13, 0, 0), (28, 9, 0, 0), (34, 4, 0, 0), (62, 0, 0, 0)], **{f"foot{n}_p": air(-6 if n[0] == "F" else -4) for n in feet}, roof_p=[(14, 0, 0, 0), (20, 0, 1, 0), (28, 0, -3, 0), (33, 0, 2.4, 0, "in"), (40, 0, -1, 0), (46, 0, 0, 0)], roof2_r=[(28, 0, 0, 0), (33, 0, 0, 8), (40, 0, 0, -6), (50, 0, 0, 0)], jaw_r=[(10, 0, 0, 0), (16, 30, 0, 0), (40, 20, 0, 0), (60, 0, 0, 0)])
    c("lamps", 52, hull_r=[(0, 0, 0, 0), (12, 0, 30, 6), (18, 0, -26, -6, "io"), (26, 0, 26, 6), (34, 0, -22, -5), (44, 0, 4, 0), (52, 0, 0, 0)], roof_r=[(0, 0, 0, 0), (12, 0, 14, 5), (18, 0, -14, -5), (26, 0, 14, 5), (34, 0, -12, -4), (44, 0, 0, 0)], head_r=[(0, 0, 0, 0), (12, 0, -20, 0), (18, 0, 20, 0), (26, 0, -18, 0), (34, 0, 15, 0), (46, 0, 0, 0)], jaw_r=[(4, 0, 0, 0), (12, 16, 0, 0), (40, 14, 0, 0), (52, 0, 0, 0)])
    c("phase", 70, hull_p=[(0, 0, 0, 0), (10, 0, 8, 0, "out"), (24, 0, 9, 0), (32, 0, -4, 0, "in"), (40, 0, 1.5, 0), (60, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (10, 12, 0, 0), (16, 12, 0, 4), (20, 12, 0, -4), (24, 12, 0, 4), (32, -20, 0, 0, "in"), (52, -14, 0, 0), (70, 0, 0, 0)], head_r=[(0, 0, 0, 0), (10, 26, 0, 0), (32, -20, 0, 0, "in"), (56, -16, 0, 0), (70, 0, 0, 0)], jaw_r=[(24, 0, 0, 0), (32, 40, 0, 0, "over"), (56, 36, 0, 0), (68, 0, 0, 0)], roof_p=[(28, 0, 0, 0), (34, 0, -5, 0, "out"), (42, 0, .8, 0, "in"), (46, 0, 0, 0)], roof2_p=[(28, 0, 0, 0), (36, 0, -5, 0, "out"), (45, 0, .8, 0, "in"), (50, 0, 0, 0)], ropeS_r=[(22, 0, 0, 0), (28, 30, 0, 0), (33, -15, 0, 0, "in"), (42, 20, 0, 0), (48, -14, 0, 0, "in"), (60, 0, 0, 0)], bell_r=[(33, 0, 0, 0), (36, -16, 0, 0, "out"), (44, 10, 0, 0), (52, -7, 0, 0), (62, 0, 0, 0)])
    c("down", 80, hull_p=[(0, 0, 0, 0), (7, 0, 13, 0, "in"), (11, 0, 11.4, 0, "out"), (15, 0, 12.6, 0), (62, 0, 12.6, 0), (80, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (7, 10, 0, 9, "in"), (15, 8, 0, 7), (40, 9, 0, 8), (62, 8, 0, 7), (80, 0, 0, 0)], head_r=[(0, 0, 0, 0), (8, 30, 10, 0), (62, 34, 8, 0), (80, 0, 0, 0)], jaw_r=[(4, 0, 0, 0), (9, 24, 0, 0), (64, 20, 0, 0), (80, 0, 0, 0)], roof_r=[(6, 0, 0, 0), (9, 0, 0, 10, "out"), (15, 0, 0, 5), (62, 0, 0, 6), (80, 0, 0, 0)], roof2_r=[(6, 0, 0, 0), (10, 0, 0, 14, "out"), (16, 0, 0, 7), (62, 0, 0, 8), (80, 0, 0, 0)])
    c("death", 90, hull_p=[(0, 0, 0, 0), (10, 0, 3, 0), (24, 0, 2, 0), (40, 0, 13, 0, "in"), (44, 0, 11.6, 0, "out"), (48, 0, 13, 0), (90, 0, 13.4, 0)], hull_r=[(0, 0, 0, 0), (10, -12, 0, 8), (18, 8, 0, -9), (26, 0, 0, 10), (40, 6, 0, -15, "in"), (48, 5, 0, -13), (90, 5, 0, -13)], head_r=[(0, 0, 0, 0), (10, -24, 0, 0), (40, 40, 0, 14, "in"), (90, 44, 0, 14)], jaw_r=[(0, 0, 0, 0), (10, 40, 0, 0), (90, 34, 0, 0)], roof_p=[(40, 0, 0, 0), (52, 0, 6, 0, "in"), (56, 1, 5, 0), (90, 1, 6, 0)], roof_r=[(40, 0, 0, 0), (52, 0, 0, -16, "in"), (90, 2, 0, -17)], roof2_p=[(44, 0, 0, 0), (56, -8, 8, -2, "in"), (66, -16, 24, -4, "in"), (90, -17, 25, -4)], roof2_r=[(44, 0, 0, 0), (66, -10, 20, -62, "in"), (72, -10, 22, -54), (90, -10, 22, -58)], bell_p=[(48, 0, 0, 0), (60, 0, 7, 0, "in"), (90, 0, 7, 0)], bell_r=[(20, 0, 0, 0), (28, -16, 0, 0), (40, 14, 0, 0), (60, 0, 0, 24), (90, 0, 0, 26)])


def clips_crab(s):
    c = s.clip; legs = [f"shin{n}{i}" for n in "LR" for i in range(3)]
    c("idle", 60, True, hull_p=osc(60, y=(.45, 0)), hull_r=osc(60, z=(1.2, .1), x=(.7, .3)), kiln_r=osc(60, z=(.8, .35)), mandL_r=osc(60, x=(9, 0), k=3), mandR_r=osc(60, x=(9, .5), k=3), palpL_r=osc(60, z=(12, .2), k=2), palpR_r=osc(60, z=(12, .7), k=2), armR_r=osc(60, x=(3, .2), y=(2, 0)), armL_r=osc(60, x=(3, .6), y=(2, .4)), pinchR_r=osc(60, y=(5, .3), base=(0, -8, 0)), pinchL_r=osc(60, y=(5, .8), base=(0, 8, 0)), door_r=osc(60, y=(3, 0), base=(0, -3, 0), k=2))
    c("idle2", 40, True, hull_p=osc(40, y=(.8, 0), base=(0, -1, 0)), hull_r=osc(40, z=(2, .1), x=(1.4, .3)), kiln_s=osc(40, x=(.025, 0), y=(.02, .5), z=(.025, 0), base=(1.01, 1, 1.01)), mandL_r=osc(40, x=(14, 0), k=3), mandR_r=osc(40, x=(14, .5), k=3), palpL_r=osc(40, z=(16, .2), k=2), palpR_r=osc(40, z=(16, .7), k=2), armR_r=osc(40, x=(5, .2), base=(-14, -4, 0)), armL_r=osc(40, x=(5, .6), base=(-14, 4, 0)), pinchR_r=osc(40, y=(9, .3), base=(0, -18, 0)), pinchL_r=osc(40, y=(9, .8), base=(0, 18, 0)), door_r=osc(40, y=(9, 0), base=(0, -40, 0), k=2))
    c("intro", 66, hull_p=[(0, 0, 15, 0), (12, 0, 15, 0), (30, 0, -2, 0, "io"), (38, 0, .5, 0), (48, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (12, 0, 0, 0), (18, 0, 0, 7), (24, 0, 0, -7), (32, -14, 0, 0), (52, -8, 0, 0), (66, 0, 0, 0)], armR_r=[(0, 34, -20, 0), (22, 30, -20, 0), (34, -62, 20, 0, "over"), (52, -58, 18, 0), (66, 0, 0, 0)], armL_r=[(0, 34, 20, 0), (22, 30, 20, 0), (34, -62, -20, 0, "over"), (52, -58, -18, 0), (66, 0, 0, 0)], pinchR_r=[(30, 0, 0, 0), (36, 0, -36, 0), (39, 0, 4, 0, "in"), (43, 0, -36, 0), (46, 0, 4, 0, "in"), (54, 0, -20, 0), (66, 0, 0, 0)], pinchL_r=[(30, 0, 0, 0), (36, 0, 36, 0), (39, 0, -4, 0, "in"), (43, 0, 36, 0), (46, 0, -4, 0, "in"), (54, 0, 20, 0), (66, 0, 0, 0)], door_r=[(30, 0, 0, 0), (36, 0, -80, 0, "over"), (56, 0, -70, 0), (66, 0, 0, 0)], stack_r=[(30, 0, 0, 0), (36, -8, 0, 0), (44, 5, 0, 0), (54, 0, 0, 0)])
    c("snap", 32, hull_r=[(0, 0, 0, 0), (9, -5, -20, 3), (12, 7, 14, -2, "in"), (18, 5, 11, -1), (32, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (9, 0, .5, 3), (12, 0, 1, -4, "in"), (20, 0, .6, -3), (32, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (9, -20, -34, 0, "out"), (12, -4, 28, 0, "in"), (18, -3, 26, 0), (32, 0, 0, 0)], foreR_r=[(0, 0, 0, 0), (9, 0, 46, 0), (12, 0, -14, 0, "in"), (18, 0, -12, 0), (32, 0, 0, 0)], clawR_r=[(0, 0, 0, 0), (9, 0, 20, 12), (12, 0, -10, 0, "in"), (32, 0, 0, 0)], pinchR_r=[(0, 0, 0, 0), (8, 0, -46, 0, "out"), (11, 0, -46, 0), (13, 0, 6, 0, "in"), (20, 0, 6, 0), (32, 0, 0, 0)])
    c("hammer", 50, hull_r=[(0, 0, 0, 0), (18, -22, 0, 0, "out"), (21, -23, 0, 0), (24, 14, 0, 0, "in"), (31, 9, 0, 0), (50, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (18, 0, -4, 3, "out"), (21, 0, -4.5, 3), (24, 0, 4.5, -3, "in"), (31, 0, 3.5, -2), (50, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (18, -96, 16, 0, "out"), (21, -100, 16, 0), (24, 14, 10, 0, "in"), (32, 12, 10, 0), (50, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (18, -96, -16, 0, "out"), (21, -100, -16, 0), (24, 14, -10, 0, "in"), (32, 12, -10, 0), (50, 0, 0, 0)], foreR_r=[(0, 0, 0, 0), (18, -34, 0, 0), (24, 6, 0, 0, "in"), (50, 0, 0, 0)], foreL_r=[(0, 0, 0, 0), (18, -34, 0, 0), (24, 6, 0, 0, "in"), (50, 0, 0, 0)], stack_r=[(18, -7, 0, 0), (25, 12, 0, 0, "out"), (31, -6, 0, 0), (38, 0, 0, 0)], shinL0_p=[(6, 0, 0, 0), (18, 0, -7, -3), (24, 0, 0, 0, "in")], shinR0_p=[(6, 0, 0, 0), (18, 0, -7, -3), (24, 0, 0, 0, "in")])
    c("flame", 88, hull_r=[(0, 0, 0, 0), (16, -14, 32, 0), (22, -14, 34, 0), (26, 6, 34, 0, "in"), (46, 6, -34, 0), (66, 6, 34, 0), (76, 0, 8, 0), (88, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (22, 0, -2, 3), (26, 0, 1.5, -2, "in"), (66, 0, 1.5, -2), (88, 0, 0, 0)], kiln_s=[(0, 1, 1, 1), (20, 1.13, .94, 1.13), (26, .96, 1.05, .96, "in"), (31, 1.05, .98, 1.05), (36, .97, 1.03, .97), (41, 1.05, .98, 1.05), (46, .97, 1.03, .97), (51, 1.05, .98, 1.05), (56, .97, 1.03, .97), (66, 1, 1, 1)], armR_r=[(0, 0, 0, 0), (20, -26, -30, 0), (66, -24, -30, 0), (88, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (20, -26, 30, 0), (66, -24, 30, 0), (88, 0, 0, 0)], mandL_r=[(16, 0, 0, 0), (24, 0, 0, -46, "over"), (66, 0, 0, -46), (78, 0, 0, 0)], mandR_r=[(16, 0, 0, 0), (24, 0, 0, 46, "over"), (66, 0, 0, 46), (78, 0, 0, 0)], door_r=[(10, 0, 0, 0), (22, 0, -95, 0, "over"), (68, 0, -90, 0), (80, 0, 0, 0)])
    mt = lambda f0: [(0, *f0)]
    kick = [k for t in (22, 30, 38, 46) for k in ((t, 0, 0, 0), (t + 2, 0, 2.6, 0, "out"), (t + 6, 0, 0, 0))]
    c("mortar", 66, hull_r=[(0, 0, 0, 0), (16, 20, 0, 0), (50, 18, 0, 0), (66, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (16, 0, 2.5, 0)] + [(t, x, y + 2.5, z, *e) for t, x, y, z, *e in kick] + [(66, 0, 0, 0)], stack_r=[(0, 0, 0, 0), (16, 10, 0, 0)] + [k for t in (22, 30, 38, 46) for k in ((t, 10, 0, 0), (t + 2, -9, 0, 0, "out"), (t + 6, 10, 0, 0))] + [(66, 0, 0, 0)], stack_s=[(0, 1, 1, 1)] + [k for t in (22, 30, 38, 46) for k in ((t - 3, 1.2, .86, 1.2), (t, .9, 1.16, .9, "in"), (t + 4, 1, 1, 1))], armR_r=[(0, 0, 0, 0), (14, 16, -14, 0), (52, 16, -14, 0), (66, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (14, 16, 14, 0), (52, 16, 14, 0), (66, 0, 0, 0)])
    c("scuttle", 58, hull_r=[(0, 0, 0, 0), (12, -4, 70, 8), (44, 2, 76, -6), (50, 0, 60, 4), (58, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (12, 0, 3, 0), (18, 0, 0, 0)] + [(18 + i * 4, 0, (-1.5, 1)[i % 2], 0) for i in range(1, 7)] + [(48, 0, 3, 0), (58, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (12, -52, 24, 0, "out"), (44, -50, 24, 0), (58, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (12, -30, -10, 0), (44, -28, -10, 0), (58, 0, 0, 0)], pinchR_r=[(8, 0, 0, 0), (12, 0, -40, 0)] + [(12 + i * 5, 0, (4, -40)[i % 2], 0) for i in range(1, 7)] + [(58, 0, 0, 0)])
    c("phase", 70, hull_p=[(0, 0, 0, 0), (10, 0, 8, 0), (28, 0, 8, 0), (34, 0, -5, 0, "in"), (48, 0, -2, 0), (70, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (10, 10, 0, 0)] + [(10 + i * 3, 10, 0, (5, -5)[i % 2]) for i in range(1, 7)] + [(34, -18, 0, 0, "in"), (54, -14, 0, 0), (70, 0, 0, 0)], kiln_s=[(0, 1, 1, 1), (28, 1.2, .88, 1.2), (34, .94, 1.12, .94, "in"), (42, 1.06, .98, 1.06), (54, 1, 1, 1)], armR_r=[(0, 0, 0, 0), (12, 22, 26, 0), (28, 22, 26, 0), (34, -76, -26, 0, "over"), (56, -70, -24, 0), (70, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (12, 22, -26, 0), (28, 22, -26, 0), (34, -76, 26, 0, "over"), (56, -70, 24, 0), (70, 0, 0, 0)], pinchR_r=[(30, 0, 0, 0), (35, 0, -46, 0), (56, 0, -42, 0), (70, 0, 0, 0)], pinchL_r=[(30, 0, 0, 0), (35, 0, 46, 0), (56, 0, 42, 0), (70, 0, 0, 0)], door_r=[(28, 0, 0, 0), (34, 0, -120, 0, "over"), (56, 0, -100, 0), (70, 0, 0, 0)])
    c("down", 80, hull_p=[(0, 0, 0, 0), (6, 0, 6.6, 0, "in"), (9, 0, 5.2, 0), (13, 0, 6.4, 0), (62, 0, 6.4, 0), (80, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (6, 6, 0, -8, "in"), (13, 4, 0, -6), (62, 4, 0, -6), (80, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (8, 24, -24, 0), (62, 25, -24, 0), (80, 0, 0, 0)], armL_r=[(0, 0, 0, 0), (8, 24, 24, 0), (62, 25, 24, 0), (80, 0, 0, 0)], stalkL_r=[(0, 0, 0, 0), (9, 50, 0, 30), (62, 46, 0, 26), (72, 0, 0, 0, "over")], stalkR_r=[(0, 0, 0, 0), (9, 50, 0, -30), (62, 46, 0, -26), (72, 0, 0, 0, "over")], stack_r=[(5, 0, 0, 0), (9, 0, 0, -12, "out"), (15, 0, 0, -5), (80, 0, 0, 0)], door_r=[(5, 0, 0, 0), (10, 0, -70, 0, "over"), (62, 0, -60, 0), (80, 0, 0, 0)])
    c("death", 90, hull_p=[(0, 0, 0, 0), (8, 0, -4, 0), (18, 0, 3, 0), (28, 0, -2, 0), (40, 0, 6.4, 0, "in"), (90, 0, 6.8, 0)], hull_r=[(0, 0, 0, 0), (8, -20, 20, 0), (18, 6, -24, 8), (28, -8, 14, -10), (40, 5, 6, 9, "in"), (90, 5, 6, 10)], armR_r=[(0, 0, 0, 0), (8, -80, -20, 0), (28, -60, 10, 0), (40, 26, -30, 0, "in"), (90, 27, -30, 0)], armL_r=[(0, 0, 0, 0), (8, -80, 20, 0), (28, -60, -10, 0), (40, 26, 30, 0, "in"), (90, 27, 30, 0)], kiln_s=[(40, 1, 1, 1), (58, 1.16, .92, 1.16), (62, 1.02, .96, 1.02, "in"), (90, 1, .95, 1)], stack_r=[(56, 0, 0, 0), (62, 0, 0, 10), (76, 6, 0, 82, "in"), (80, 6, 0, 74), (84, 6, 0, 80)], stack_p=[(62, 0, 0, 0), (76, 8, 5, 0, "in"), (90, 8, 5, 0)], door_r=[(20, 0, 0, 0), (30, 0, -130, 0, "over"), (90, 0, -130, 0)], stalkL_r=[(38, 0, 0, 0), (46, 60, 0, 40), (90, 62, 0, 42)], stalkR_r=[(38, 0, 0, 0), (46, 60, 0, -40), (90, 62, 0, -42)])


def aim(R, rest, want):  # euler angles that turn `rest` to the direction `want`, seen from a parent already turned by R
    a = np.array(rest, float); b = R.T @ (np.array(want, float) / np.linalg.norm(want)); v = np.cross(a, b); c = a @ b; K = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]]); m = np.eye(3) + K + K @ K / (1 + c) if c > -.999 else np.diag([1., -1, -1])
    return tuple(math.degrees(x) for x in (math.atan2(m[2, 1], m[2, 2]), math.asin(np.clip(-m[2, 0], -1, 1)), math.atan2(m[1, 0], m[0, 0])))
# spider limbs of the loom: directions of the two segments as (outwards, down, back)
LIMB = dict(open=(((.8, -.75, -.45), (.45, .8, -.55)), ((.9, -.25, -.35), (.35, 1, -.2))), up=(((.35, -1, .1), (.3, -.8, .5)), ((.6, -.7, .3), (.5, -.6, .5))), stab=(((.3, -.35, -1), (-.1, .75, -.8)), ((.4, -.1, -1), (-.1, .5, -.9))), limp=(((.7, .5, .1), (.1, 1, .1)), ((.7, .6, 0), (.3, 1, -.2))))
def limbs(*keys, only=None):  # keys: (t, pose or None for folded[, ease]); the four limbs breathe a little out of step
    out = {}
    for i in range(4) if only is None else (only,):
        sg = -1 if i % 2 == 0 else 1; ra = (0, 1, 0) if i < 2 else (0, -1, 0); A, B = [], []
        for k in keys:
            t, pose, w, e = k[0], k[1], k[2] if len(k) > 3 else 0, k[3:] or k[2:]
            if pose is None: a = b = (0, 0, 0)
            else:
                da, db = LIMB[pose][i // 2]; w = .10 * sin(w * 2 * pi + i * 1.6); da, db = (sg * da[0], da[1] + w, da[2]), (sg * db[0], db[1], db[2] + w); a = aim(np.eye(3), ra, da); b = aim(rotm(*a), (0, -ra[1], 0), db)
            A.append((t, *a, *e)); B.append((t, *b, *e))
        out[f"limb{i}a_r"], out[f"limb{i}b_r"] = A, B
    return out


def clips_loom(s):
    c = s.clip; hed = dict(heddle0_p=osc(24, y=(2.6, 0)), heddle1_p=osc(24, y=(2.6, .5)))
    def cyc(T, k): return dict(heddle0_p=osc(T, y=(2.6, 0), k=k), heddle1_p=osc(T, y=(2.6, .5), k=k), cogR_r=[(0, 0, 0, 0, "lin"), (T, 360, 0, 0, "lin")], cogL_r=[(0, 0, 0, 0, "lin"), (T, 360, 0, 0, "lin")], orbit_r=[(0, 0, 0, 0, "lin"), (T, 0, 360, 0, "lin")])
    c("idle", 96, True, hull_p=osc(96, y=(1.3, 0)), hull_r=osc(96, x=(1.4, .3), z=(1.0, .1)), chest_r=osc(96, x=(1.8, .2)), head_r=osc(96, z=(4, .15), x=(2, .4), k=1), armR0_r=osc(96, x=(4, .1), z=(3, .3), base=(-8, 0, 4)), armL0_r=osc(96, x=(4, .6), z=(3, .8), base=(-8, 0, -4)), handR0_r=osc(96, x=(7, .3), k=2), handL0_r=osc(96, x=(7, .8), k=2), armR1_r=osc(96, x=(6, .2), z=(5, 0), k=2), armL1_r=osc(96, x=(6, .7), z=(5, .5), k=2), handR1_r=osc(96, z=(16, .2), k=4), handL1_r=osc(96, z=(16, .7), k=4), **cyc(96, 4))
    open_ = limbs(*[(t, "open", t / 48, "lin") for t in range(0, 49, 4)])
    c("idle2", 48, True, hull_p=osc(48, y=(1.8, 0), base=(0, -4, 0)), hull_r=osc(48, x=(2, .3), z=(2, .1), base=(6, 0, 0)), head_r=osc(48, z=(9, .15), x=(3, .4), base=(-8, 0, 0)), armR0_r=osc(48, x=(6, .1), base=(-34, 0, 26)), armL0_r=osc(48, x=(6, .6), base=(-34, 0, -26)), armR1_r=osc(48, x=(8, .2), z=(8, 0), base=(-10, 0, 20)), armL1_r=osc(48, x=(8, .7), z=(8, .5), base=(-10, 0, -20)), **open_, **cyc(48, 4))
    c("intro", 70, hull_p=[(0, 0, 10, 0), (30, 0, -4, 0, "out"), (50, 0, 0, 0)], loom_s=[(0, 1, .02, 1), (8, 1, .02, 1), (30, 1, 1.06, 1, "out"), (38, 1, 1, 1)], chest_s=[(0, .02, .02, .02), (20, .02, .02, .02), (38, 1, 1, 1, "over")], skirt0_s=[(0, .02, .02, .02), (16, .02, .02, .02), (36, 1, 1, 1, "over")], orbit_s=[(0, .1, 1, .1), (40, .1, 1, .1), (56, 1, 1, 1, "out")], orbit_r=[(0, 0, 0, 0), (70, 0, 720, 0, "out")], head_r=[(0, 40, 0, 0), (40, 40, 0, 0), (50, -8, 0, 0, "over"), (70, 0, 0, 0)], armR0_r=[(36, 0, 0, 0), (50, -60, 0, 60, "out"), (70, 0, 0, 0)], armL0_r=[(36, 0, 0, 0), (50, -60, 0, -60, "out"), (70, 0, 0, 0)], armR1_r=[(36, 0, 0, 0), (52, -40, 0, 40, "out"), (70, 0, 0, 0)], armL1_r=[(36, 0, 0, 0), (52, -40, 0, -40, "out"), (70, 0, 0, 0)])
    thr = lambda a, sg: [(0, 0, 0, 0), (a - 5, -70, sg * 10, sg * 60, "out"), (a, -96, sg * -36, sg * -8, "in"), (a + 6, -80, sg * -30, 0), (54, 0, 0, 0)]
    c("needles", 54, chest_r=[(0, 0, 0, 0), (9, -6, 26, 0), (14, 9, -28, 0, "in"), (21, -4, -30, 0), (26, 9, 28, 0, "in"), (34, -10, 0, 0), (38, 14, 0, 0, "in"), (54, 0, 0, 0)], armR0_r=thr(14, 1), foreR0_r=[(0, 0, 0, 0), (9, -70, 0, 0), (14, 0, 0, 0, "in"), (54, 0, 0, 0)], armL0_r=thr(26, -1), foreL0_r=[(12, 0, 0, 0), (21, -70, 0, 0), (26, 0, 0, 0, "in"), (54, 0, 0, 0)], armR1_r=[(26, 0, 0, 0), (33, -60, 0, 70, "out"), (38, -90, -50, 0, "in"), (54, 0, 0, 0)], armL1_r=[(26, 0, 0, 0), (33, -60, 0, -70, "out"), (38, -90, 50, 0, "in"), (54, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (14, 0, 0, -1.5, "in"), (26, 0, 0, -1.5), (33, 0, -2, 2), (38, 0, .5, -3, "in"), (54, 0, 0, 0)], head_r=[(0, 0, 0, 0), (14, 6, 12, 0), (26, 6, -12, 0), (38, 10, 0, 0, "in"), (54, 0, 0, 0)])
    pull = lambda sg: [(0, 0, 0, 0), (14, -120, 0, sg * 30, "out"), (20, -124, 0, sg * 34), (24, -20, 0, sg * 50, "in"), (40, -16, 0, sg * 46), (60, 0, 0, 0)]
    c("snare", 60, armR0_r=pull(1), armL0_r=pull(-1), armR1_r=pull(1), armL1_r=pull(-1), hull_p=[(0, 0, 0, 0), (18, 0, -4, 0, "out"), (24, 0, 2, 0, "in"), (40, 0, 1.5, 0), (60, 0, 0, 0)], head_r=[(0, 0, 0, 0), (16, -24, 0, 0), (24, 18, 0, 0, "in"), (42, 14, 0, 0), (60, 0, 0, 0)], chest_r=[(0, 0, 0, 0), (16, -12, 0, 0), (24, 14, 0, 0, "in"), (42, 10, 0, 0), (60, 0, 0, 0)], weave1_r=[(18, 0, 0, 0), (26, 24, 0, 0, "out"), (44, 0, 0, 0)])
    c("shuttles", 84, orbit_r=[(0, 0, 0, 0), (20, 0, 200, 0, "in"), (66, 0, 1640, 0, "lin"), (84, 0, 1800, 0, "out")], orbit_s=[(0, 1, 1, 1), (12, .5, 1, .5), (20, 1, 1, 1), (36, 2.7, 1, 2.7), (52, 3.0, 1, 3.0), (66, 1.6, 1, 1.6), (84, 1, 1, 1)], hull_r=[(0, 0, 0, 0), (20, 0, -30, 0), (66, 0, 330, 0), (84, 0, 360, 0, "out")], armR0_r=[(0, 0, 0, 0), (18, -30, 0, 84, "out"), (66, -30, 0, 80), (84, 0, 0, 0)], armL0_r=[(0, 0, 0, 0), (18, -30, 0, -84, "out"), (66, -30, 0, -80), (84, 0, 0, 0)], head_r=[(0, 0, 0, 0), (18, -16, 0, 0), (66, -14, 0, 0), (84, 0, 0, 0)])
    c("lash", 44, chest_r=[(0, 0, 0, 0), (9, -4, -40, 0), (14, 10, 44, 0, "in"), (20, 4, 48, 0), (26, 12, -44, 0, "in"), (44, 0, 0, 0)], armR0_r=[(0, 0, 0, 0), (9, -60, 0, 80), (14, -84, -60, 10, "in"), (26, -40, 0, 0), (44, 0, 0, 0)], armR1_r=[(0, 0, 0, 0), (9, -40, 0, 70), (14, -80, -50, 0, "in"), (28, 0, 0, 0)], armL0_r=[(12, 0, 0, 0), (20, -60, 0, -80), (26, -84, 60, -10, "in"), (44, 0, 0, 0)], armL1_r=[(12, 0, 0, 0), (20, -40, 0, -70), (26, -80, 50, 0, "in"), (44, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (9, 0, -1, 2), (14, 0, .5, -5, "in"), (20, 0, 0, -3), (26, 0, .5, -7, "in"), (44, 0, 0, 0)], head_r=[(0, 0, 0, 0), (14, 8, -20, 0), (26, 8, 20, 0), (44, 0, 0, 0)])
    stabs = {}; [stabs.update(limbs((0, "open"), (t - 9, "up", "out"), (t, "stab", "in"), (t + 7, "stab"), (58, "open"), only=i)) for i, t in enumerate((18, 26, 34, 42))]
    c("impale", 58, **stabs, hull_r=[(0, 0, 0, 0), (12, -14, 0, 0), (18, 16, 0, -4, "in"), (26, 17, 0, 4), (34, 18, 0, -4), (42, 20, 0, 4), (58, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (12, 0, -4, 2), (18, 0, 0, -3, "in"), (42, 0, 0, -3), (58, 0, 0, 0)], head_r=[(0, 0, 0, 0), (18, 16, 0, 14), (42, 16, 0, -14), (58, 0, 0, 0)])
    c("phase", 70, **limbs((0, None), (24, None), (37, "up", "over"), (52, "up"), (66, "open")), hull_p=[(0, 0, 0, 0), (12, 0, 5, 0), (24, 0, 5, 0), (34, 0, -8, 0, "out"), (56, 0, -5, 0), (70, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (12, 26, 0, 0), (24, 28, 0, 0), (34, -18, 0, 0, "out"), (70, 0, 0, 0)], head_r=[(0, 0, 0, 0), (12, 30, 0, 0)] + [(12 + i * 2.4, 30, (9, -9)[i % 2], (12, -12)[i % 2]) for i in range(1, 6)] + [(34, -34, 0, 0, "over"), (56, -26, 0, 0), (70, 0, 0, 0)], armR0_r=[(0, 0, 0, 0), (12, -110, -50, 0), (24, -112, -52, 0), (34, -70, 0, 100, "over"), (70, 0, 0, 0)], armL0_r=[(0, 0, 0, 0), (12, -110, 50, 0), (24, -112, 52, 0), (34, -70, 0, -100, "over"), (70, 0, 0, 0)], armR1_r=[(24, 0, 0, 0), (36, -60, 0, 60, "over"), (70, 0, 0, 0)], armL1_r=[(24, 0, 0, 0), (36, -60, 0, -60, "over"), (70, 0, 0, 0)], orbit_s=[(0, 1, 1, 1), (24, .3, 1, .3), (36, 2.2, 1, 2.2, "out"), (70, 1, 1, 1)], orbit_r=[(0, 0, 0, 0), (70, 0, 1080, 0, "out")])
    c("down", 80, hull_p=[(0, 0, 0, 0), (9, 0, 3.4, 0, "in"), (62, 0, 3.4, 0), (80, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (9, 14, 0, -5, "in"), (62, 13, 0, -5), (80, 0, 0, 0)], chest_r=[(0, 0, 0, 0), (10, 26, 0, 0, "in"), (62, 27, 0, 0), (80, 0, 0, 0)], head_r=[(0, 0, 0, 0), (11, 34, 0, 16), (62, 36, 0, 14), (80, 0, 0, 0)], **{f"arm{a}_r": [(0, 0, 0, 0), (10, -34, 0, 8 * sg), (62, -36, 0, 8 * sg), (80, 0, 0, 0)] for a, sg in (("R0", 1), ("L0", -1), ("R1", 1), ("L1", -1))}, orbit_p=[(0, 0, 0, 0), (12, 0, 12, 0, "in"), (62, 0, 12, 0), (80, 0, 0, 0)])
    c("death", 90, **limbs((0, "up"), (40, "up"), (62, "limp", "in"), (90, "limp")), hull_p=[(0, 0, 0, 0), (10, 0, -4, 0), (60, 0, 3, 0), (90, 0, 3.4, 0)], hull_r=[(0, 0, 0, 0), (10, -16, 0, 0), (60, 10, 50, 0), (90, 12, 70, 0)], head_r=[(0, 0, 0, 0), (10, -36, 0, 0), (40, -30, 0, 20), (60, 40, 0, 20), (90, 44, 0, 20)], armR0_r=[(0, 0, 0, 0), (12, -120, 0, 40, "out"), (40, -130, 0, 30), (62, -20, 0, 0)], armL0_r=[(0, 0, 0, 0), (12, -120, 0, -40, "out"), (40, -130, 0, -30), (62, -20, 0, 0)], skirt0_s=[(24, 1, 1, 1), (70, .5, 1.05, .5), (90, .04, 1.1, .04, "in")], chest_s=[(50, 1, 1, 1), (90, .04, 1.2, .04, "in")], loom_r=[(40, 0, 0, 0), (64, -84, 0, 0, "in"), (68, -78, 0, 0), (72, -84, 0, 0)], loom_p=[(40, 0, 0, 0), (64, 0, 15, 4, "in")], orbit_p=[(20, 0, 0, 0), (40, 0, 15, 0, "in")], orbit_s=[(0, 1, 1, 1), (40, 1.4, 1, 1.4)])


def wing(sg_n, T, amp, base=0., lag=.09, k=1):  # travelling wave from shoulder to tip
    out = {}
    for n, sg in (("L", -1), ("R", 1)):
        for i in range(5): out[f"wing{n}{i}_r"] = osc(T, z=(sg * amp * (.55 + .16 * i), i * lag), base=(0, 0, sg * base), k=k)
    return out
def clips_ray(s):
    c = s.clip; tail = lambda T, a, k=1: {f"tail{i}_r": osc(T, y=(a * (.6 + .14 * i), i * .10), x=(a * .35, .3 + i * .1), k=k) for i in range(7)}
    c("idle", 72, True, **wing(0, 72, 8), **tail(72, 5), hull_p=osc(72, y=(1.6, .30)), hull_r=osc(72, x=(1.6, .5)), jaw_r=osc(72, x=(2, .2), base=(2, 0, 0)))
    c("idle2", 44, True, **wing(0, 44, 11), **tail(44, 8), hull_p=osc(44, y=(2.2, .30)), hull_r=osc(44, x=(2.6, .5), z=(3, 0)), jaw_r=osc(44, x=(4, .2), base=(9, 0, 0)))
    c("intro", 70, hull_p=[(0, 0, -44, 60), (40, 0, 2, 0, "out"), (56, 0, 0, 0)], hull_r=[(0, 30, 0, 50), (24, 20, 0, 30), (42, -16, 0, 0), (60, 0, 0, 0)], jaw_r=[(38, 0, 0, 0), (46, 26, 0, 0), (62, 22, 0, 0), (70, 0, 0, 0)], lamp_s=[(0, .4, .4, .4), (40, .4, .4, .4), (50, 1.2, 1.2, 1.2, "over"), (60, 1, 1, 1)], **{f"wing{n}{i}_r": [(0, 0, 0, sg * 14), (24, 0, 0, sg * 10), (34, 0, 0, sg * -16), (44, 0, 0, sg * 14, "out"), (60, 0, 0, 0)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)})
    tuck = lambda sg: [(0, 0, 0, 0), (14, 0, 0, sg * 15, "out"), (20, 0, sg * 7, sg * -9, "in"), (42, 0, sg * 7, sg * -7), (50, 0, 0, sg * 12, "out"), (64, 0, 0, 0)]
    c("dive", 64, hull_r=[(0, 0, 0, 0), (14, -34, 0, 0, "out"), (20, 26, 0, 0, "in"), (30, 8, 0, 14), (42, -10, 0, -8), (52, -20, 0, 0), (64, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (14, 0, -6, 4), (20, 0, 0, 0)], jaw_r=[(10, 0, 0, 0), (18, 34, 0, 0), (40, 30, 0, 0), (48, 0, 0, 0, "in")], **{f"wing{n}{i}_r": tuck(sg) for n, sg in (("L", -1), ("R", 1)) for i in range(5)}, **{f"tail{i}_r": [(0, 0, 0, 0), (14, 10, 0, 0), (22, -6, 0, 0), (44, 4, 0, 0), (64, 0, 0, 0)] for i in range(7)})
    c("bloom", 56, hull_r=[(0, 0, 0, 0), (18, -26, 0, 0), (24, 18, 0, 0, "in"), (36, 14, 0, 0), (56, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (18, 0, -4, 2), (24, 0, 2, -3, "in"), (56, 0, 0, 0)], lure0_r=[(0, 0, 0, 0), (18, -30, 0, 0, "out"), (24, 34, 0, 0, "in"), (36, 26, 0, 0), (56, 0, 0, 0)], lure2_r=[(0, 0, 0, 0), (18, -20, 0, 0), (25, 26, 0, 0, "in"), (56, 0, 0, 0)], **{f"wing{n}{i}_r": [(0, 0, 0, 0), (18, 0, 0, sg * 13), (24, 0, 0, sg * -13, "in"), (40, 0, 0, sg * -6), (56, 0, 0, 0)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)})
    c("glare", 58, lamp_s=[(0, 1, 1, 1), (20, .72, .72, .72), (26, .7, .7, .7), (30, 1.55, 1.55, 1.55, "out"), (44, 1.3, 1.3, 1.3), (58, 1, 1, 1)], lure0_r=[(0, 0, 0, 0), (20, -26, 0, 0), (28, 12, 0, 0, "in"), (46, 10, 0, 0), (58, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (20, 10, 0, 0), (28, -18, 0, 0, "in"), (46, -14, 0, 0), (58, 0, 0, 0)], **{f"wing{n}{i}_r": [(0, 0, 0, 0), (20, 0, 0, sg * -9), (28, 0, 0, sg * 16, "in"), (46, 0, 0, sg * 13), (58, 0, 0, 0)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)})
    c("tailwhip", 40, hull_r=[(0, 0, 0, 0), (10, 0, -50, -14, "out"), (22, 6, 300, 16, "io"), (30, 0, 360, 6), (40, 0, 360, 0)], **{f"tail{i}_r": [(0, 0, 0, 0), (10, 0, 11, 0), (18, 0, -15, 0), (26, 0, -9, 0), (40, 0, 0, 0)] for i in range(7)}, jaw_r=[(4, 0, 0, 0), (12, 20, 0, 0), (30, 0, 0, 0)])
    c("volley", 42, lure0_r=[(0, 0, 0, 0)] + [k for t in (14, 20, 26) for k in ((t - 4, -16, 0, 0), (t, 16, 0, 0, "in"))] + [(42, 0, 0, 0)], lure3_r=[(0, 0, 0, 0)] + [k for t in (14, 20, 26) for k in ((t - 4, -22, 0, 0), (t, 24, 0, 0, "in"))] + [(42, 0, 0, 0)], lamp_s=[(0, 1, 1, 1)] + [k for t in (14, 20, 26) for k in ((t - 3, .85, .85, .85), (t, 1.25, 1.25, 1.25, "in"))] + [(42, 1, 1, 1)], hull_r=[(0, 0, 0, 0), (10, -10, 0, 0), (26, 8, 0, 0), (42, 0, 0, 0)])
    c("phase", 70, hull_p=[(0, 0, 0, 0), (14, 0, 6, 0), (34, 0, -8, 0, "out"), (70, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (14, 24, 0, 0), (36, -30, 360, 0, "io"), (52, -18, 360, 0), (70, 0, 360, 0)], lamp_s=[(0, 1, 1, 1), (20, .5, .5, .5), (36, 1.7, 1.7, 1.7, "out"), (70, 1, 1, 1)], jaw_r=[(20, 0, 0, 0), (36, 38, 0, 0), (56, 30, 0, 0), (70, 0, 0, 0)], **{f"wing{n}{i}_r": [(0, 0, 0, 0), (16, 0, 0, sg * -17), (36, 0, 0, sg * 17, "out"), (52, 0, 0, sg * 10), (70, 0, 0, 0)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)})
    c("down", 80, hull_p=[(0, 0, 0, 0), (12, 0, 9, 0, "in"), (16, 0, 7.6, 0), (20, 0, 8.6, 0), (62, 0, 8.6, 0), (80, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (12, 6, 0, 10, "in"), (20, 3, 0, 5), (62, 3, 0, 5), (80, 0, 0, 0)], **{f"wing{n}{i}_r": [(0, 0, 0, 0), (12, 0, 0, sg * 8), (18, 0, 0, sg * -5, "in"), (62, 0, 0, sg * -5), (80, 0, 0, 0)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)}, lure0_r=[(0, 0, 0, 0), (16, 40, 0, 14), (62, 42, 0, 14), (80, 0, 0, 0)], jaw_r=[(8, 0, 0, 0), (16, 16, 0, 0), (62, 14, 0, 0), (80, 0, 0, 0)])
    c("death", 90, hull_p=[(0, 0, 0, 0), (10, 0, -8, 0), (46, 0, 9, 0, "in"), (50, 0, 7.6, 0), (54, 0, 9, 0), (90, 0, 9.4, 0)], hull_r=[(0, 0, 0, 0), (10, -30, 0, 0), (24, 10, 60, 40), (46, 6, 110, 6, "in"), (90, 4, 112, 5)], lamp_s=[(0, 1, 1, 1), (10, 1.4, 1.4, 1.4), (60, .7, .7, .7), (90, .6, .6, .6)], lure0_r=[(0, 0, 0, 0), (10, -30, 0, 0), (50, 44, 0, 18, "in"), (90, 46, 0, 18)], **{f"wing{n}{i}_r": [(0, 0, 0, 0), (10, 0, 0, sg * 18), (24, 0, 0, sg * -12), (36, 0, 0, sg * 14), (50, 0, 0, sg * -6, "in"), (90, 0, 0, sg * -6)] for n, sg in (("L", -1), ("R", 1)) for i in range(5)})


def clips_orrery(s):
    c = s.clip; U, D_ = [f"petalU{i}" for i in range(4)], [f"petalD{i}" for i in range(4)]
    def pet(deg_keys):  # opening angle over time for all eight petals, each about its own hinge
        out = {}
        for i in range(4):
            a = math.radians(i * 90 + 45)
            for h, nm in ((-1, "U"), (1, "D")): out[f"petal{nm}{i}_r"] = [(t, h * d * cos(a), 0, h * d * sin(a), *e) for t, d, *e in deg_keys]
        return out
    iris = lambda keys: {f"iris{i}_r": [(t, 0, 0, d, *e) for t, d, *e in keys] for i in range(6)}
    spin = lambda T, a, b, d: dict(ringA_r=[(i * T / 24, 17 * sin(2 * pi * i / 24), a * i * 15, 14 * cos(2 * pi * i / 24), "lin") for i in range(25)], ringB_r=[(i * T / 24, 0, b * i * 15, 0, "lin") for i in range(25)], ringC_r=[(i * T / 24, d * i * 15, 0, 0, "lin") for i in range(25)])
    c("idle", 160, True, **spin(160, 1, -1, 1), hull_p=osc(160, y=(1.6, 0), k=2), core_r=[(0, 0, 0, 0, "lin"), (160, 0, 360, 0, "lin")], sun_r=[(0, 0, 0, 0, "lin"), (160, 0, 360, 0, "lin")], **iris(osc_i(160, 14, 10)), planA_r=[(0, 0, 0, 0, "lin"), (160, 0, -720, 0, "lin")])
    c("idle2", 80, True, **spin(80, 1, -1, 1), hull_p=osc(80, y=(2.4, 0), k=2), hull_r=osc(80, z=(5, 0), x=(4, .25)), core_r=[(0, 0, 0, 0, "lin"), (80, 0, 720, 0, "lin")], core_s=osc(80, x=(.10, 0), y=(.10, 0), z=(.10, 0), base=(1.22, 1.22, 1.22), k=4), **pet([(t, 58 + 7 * sin(2 * pi * t / 40), "lin") for t in range(0, 81, 5)]), sun_r=[(0, 0, 0, 0, "lin"), (80, 0, -360, 0, "lin")], **iris(osc_i(80, 24, 14)))
    c("intro", 70, hull_p=[(0, 0, 0, 0), (70, 0, 0, 0)], shell_s=[(0, .02, .02, .02), (30, 1.1, 1.1, 1.1, "out"), (38, 1, 1, 1)], core_s=[(0, .3, .3, .3), (16, 1.6, 1.6, 1.6, "out"), (30, .9, .9, .9), (40, 1, 1, 1)], ringA_s=[(0, .02, .02, .02), (18, .02, .02, .02), (40, 1, 1, 1, "over")], ringB_s=[(0, .02, .02, .02), (24, .02, .02, .02), (46, 1, 1, 1, "over")], ringC_s=[(0, .02, .02, .02), (30, .02, .02, .02), (52, 1, 1, 1, "over")], eye_s=[(0, .02, .02, .02), (40, .02, .02, .02), (54, 1, 1, 1, "over")], sun_s=[(0, .02, .02, .02), (36, .02, .02, .02), (52, 1, 1, 1, "over")], pend0_s=[(0, 1, .02, 1), (40, 1, .02, 1), (56, 1, 1, 1, "over")], ringA_r=[(0, 0, 0, 0), (70, 360, 360, 0, "out")], ringB_r=[(0, 0, 0, 0), (70, 0, -720, 0, "out")], ringC_r=[(0, 0, 0, 0), (70, 720, 0, 0, "out")])
    c("volley", 50, eye_p=[(0, 0, 0, 0)] + [k for t in (14, 20, 26, 32) for k in ((t - 1, 0, 0, -1), (t + 1, 0, 0, 3.4, "out"))] + [(50, 0, 0, 0)], hull_r=[(0, 0, 0, 0)] + [k for t in (14, 20, 26, 32) for k in ((t - 1, 3, 0, 0), (t + 1, -7, 0, 0, "out"))] + [(50, 0, 0, 0)], **iris([(0, 0), (12, 46, "out"), (36, 46), (50, 0)]), core_s=[(0, 1, 1, 1)] + [k for t in (14, 20, 26, 32) for k in ((t - 3, .85, .85, .85), (t, 1.25, 1.25, 1.25, "in"))] + [(50, 1, 1, 1)])
    c("saw", 72, hull_p=[(0, 0, 0, 0), (18, 0, 6, 0), (52, 0, 6, 0), (72, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (14, 0, 0, 14), (22, 0, 0, -8), (52, 0, 0, 8), (72, 0, 0, 0)], ringA_r=[(0, 0, 0, 0), (18, 0, 360, 0, "in"), (52, 0, 2880, 0, "lin"), (72, 0, 3240, 0, "out")], ringB_r=[(0, 0, 0, 0), (16, 90, 0, 0), (18, 90, 180, 0, "in"), (52, 90, -2340, 0, "lin"), (62, 90, -2520, 0, "out"), (72, 0, -2520, 0)], ringC_r=[(0, 0, 0, 0), (16, 0, 0, 90), (52, 2160, 0, 90, "lin"), (62, 2340, 0, 90, "out"), (72, 2520, 0, 0)], ringA_s=[(0, 1, 1, 1), (20, 1.25, 1, 1.25), (52, 1.25, 1, 1.25), (72, 1, 1, 1)])
    c("beams", 124, hull_p=[(0, 0, 0, 0), (24, 0, 5, 0), (104, 0, 5, 0), (124, 0, 0, 0)], ringA_r=[(0, 0, 0, 0), (22, 0, 180, 0), (28, 0, 180, 0), (104, 0, 640, 0, "lin"), (124, 0, 720, 0, "out")], ringB_r=[(0, 0, 0, 0), (22, 0, 90, 0), (104, 0, -270, 0, "lin"), (124, 0, -360, 0, "out")], core_s=[(0, 1, 1, 1), (22, .7, .7, .7), (28, 1.5, 1.5, 1.5, "in"), (104, 1.4, 1.4, 1.4), (124, 1, 1, 1)], **{k: v for k, v in pet([(0, 0), (22, 0), (30, 34, "over"), (104, 34), (120, 0)]).items()}, **iris([(0, 0), (24, 50), (104, 50), (124, 0)]))
    c("strike", 66, sun_r=[(0, 0, 0, 0), (30, 0, 1080, 0, "in"), (66, 0, 1440, 0, "out")], sun_s=[(0, 1, 1, 1), (26, .8, .8, .8), (31, 1.6, 1.6, 1.6, "out"), (66, 1, 1, 1)], hull_p=[(0, 0, 0, 0), (26, 0, 3, 0), (31, 0, -6, 0, "out"), (66, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (20, 20, 0, 0), (31, -22, 0, 0, "in"), (48, -16, 0, 0), (66, 0, 0, 0)], ringA_r=[(0, 0, 0, 0), (28, 90, 0, 0), (50, 90, 360, 0), (66, 0, 360, 0)])
    c("nova", 84, core_s=[(0, 1, 1, 1), (40, .35, .35, .35, "io"), (44, 2.4, 2.4, 2.4, "in"), (56, 1.6, 1.6, 1.6), (84, 1, 1, 1)], hull_p=[(0, 0, 0, 0), (40, 0, -5, 0), (44, 0, 1, 0, "in"), (84, 0, 0, 0)], **pet([(0, 0), (36, -56), (41, -58), (45, 52, "out"), (60, 40), (84, 0)]), ringA_s=[(0, 1, 1, 1), (40, .62, .62, .62), (45, 1.35, 1.35, 1.35, "out"), (84, 1, 1, 1)], ringB_s=[(0, 1, 1, 1), (40, .7, .7, .7), (45, 1.3, 1.3, 1.3, "out"), (84, 1, 1, 1)], ringA_r=[(0, 0, 0, 0), (40, 0, 720, 0, "in"), (84, 0, 1080, 0, "out")], ringB_r=[(0, 0, 0, 0), (40, 0, -720, 0, "in"), (84, 0, -1080, 0, "out")])
    c("phase", 70, hull_r=[(0, 0, 0, 0)] + [(i * 3, (4, -4)[i % 2] * i / 5, 0, (5, -5)[i % 2] * i / 5) for i in range(1, 11)] + [(34, 0, 0, 0)], shell_s=[(0, 1, 1, 1), (28, .9, .9, .9), (34, 1.12, 1.12, 1.12, "out"), (44, 1, 1, 1)], core_s=[(0, 1, 1, 1), (28, .6, .6, .6), (36, 1.9, 1.9, 1.9, "out"), (56, 1.22, 1.22, 1.22)], ringA_r=[(0, 0, 0, 0), (70, 360, 1080, 0, "io")], ringB_r=[(0, 0, 0, 0), (70, 0, -1440, 0, "io")], ringC_r=[(0, 0, 0, 0), (70, 1440, 0, 0, "io")], ringA_s=[(0, 1, 1, 1), (28, .8, .8, .8), (36, 1.25, 1.25, 1.25, "out"), (56, 1, 1, 1)], eye_p=[(0, 0, 0, 0), (28, 0, 0, 2), (34, 0, 0, -4, "out"), (50, 0, 0, 0)])
    c("down", 80, hull_p=[(0, 0, 0, 0), (12, 0, 8, 0, "in"), (15, 0, 6, 0), (19, 0, 7.6, 0), (62, 0, 7.6, 0), (80, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (12, 10, 0, 22, "in"), (19, 8, 0, 17), (62, 8, 0, 17), (80, 0, 0, 0)], ringA_r=[(0, 0, 0, 0), (14, 24, 0, -20), (62, 26, 10, -20), (80, 0, 0, 0)], ringB_r=[(0, 0, 0, 0), (14, 0, 40, 0), (62, 0, 44, 0), (80, 0, 0, 0)], core_s=[(0, 1, 1, 1), (10, .7, .7, .7), (62, .75, .75, .75), (80, 1, 1, 1)], **iris([(0, 0), (8, -30), (62, -30), (80, 0)]))
    c("death", 90, hull_p=[(0, 0, 0, 0), (40, 0, -6, 0), (60, 0, 8, 0, "in"), (64, 0, 6, 0), (68, 0, 8, 0)], hull_r=[(0, 0, 0, 0)] + [(i * 4, (8, -8)[i % 2], 0, (9, -9)[i % 2]) for i in range(1, 11)] + [(60, 14, 0, 20, "in")], ringA_r=[(0, 0, 0, 0), (40, 360, 720, 0, "in"), (62, 390, 740, 16, "in")], ringA_p=[(40, 0, 0, 0), (62, 0, 6, 0, "in")], ringB_r=[(0, 0, 0, 0), (40, 0, -900, 0, "in"), (64, 78, -930, 0, "in")], ringB_p=[(40, 0, 0, 0), (64, 9, 8, 0, "in")], ringC_r=[(0, 0, 0, 0), (40, 1080, 0, 0, "in"), (66, 1080, 0, 80, "in")], ringC_p=[(40, 0, 0, 0), (66, -8, 9, 0, "in")], core_s=[(0, 1, 1, 1), (30, 1.8, 1.8, 1.8), (40, 2.2, 2.2, 2.2), (46, .05, .05, .05, "in")], **pet([(0, 0), (36, 46), (46, 20, "in"), (62, 88, "in")]), sun_r=[(50, 0, 0, 0), (66, 60, 0, 40, "in")])
def osc_i(T, base, a): return [(T * i / 12, base + a * sin(2 * pi * i / 12), "lin") for i in range(13)]


def clips_paper(s):
    c = s.clip; fo = lambda keys: {f"fan{i}_r": [(t, 0, 0, (i - 4) * d, *e) for t, d, *e in keys] for i in range(9)}
    hideC, hideK = dict(crane_s=flat(.001, .001, .001)), dict(court_s=flat(.001, .001, .001)); mini = lambda T, k: {f"mini{i}{n}_r": osc(T, z=(sg * 34, i * .2), k=k) for i in range(3) for n, sg in (("L", -1), ("R", 1))}
    c("idle", 96, True, **hideC, hull_p=osc(96, y=(.7, 0), base=(0, -.8, 0)), court_r=osc(96, z=(1.2, .1), x=(1, .3)), head_r=osc(96, z=(3, .2), x=(2, .4)), armR_r=osc(96, x=(3, .1), base=(-22, 0, 0)), armL_r=osc(96, x=(3, .5), base=(-6, 0, 0)), foreL_r=osc(96, x=(4, .4), base=(-10, 0, 0)), handR_r=osc(96, x=(4, .3), base=(20, 0, 0)), flock_r=[(0, 0, 0, 0, "lin"), (96, 0, -360, 0, "lin")], flock_p=osc(96, y=(3, 0), k=2), **mini(96, 6), **fo([(0, 3.4)]))
    flap = lambda T, a, k=1: {f"cw{n}{i}_r": osc(T, z=(sg * a * (1 - .12 * i), i * .10), base=(0, 0, sg * (6 - i * 6)), k=k) for n, sg in (("L", -1), ("R", 1)) for i in range(3)}
    c("idle2", 28, True, **hideK, **flap(28, 24), hull_p=osc(28, y=(2.4, .55), base=(0, -3, 0)), neck0_r=osc(28, x=(4, .1)), neck1_r=osc(28, x=(5, .2)), neck2_r=osc(28, x=(5, .3)), neck4_r=osc(28, x=(8, .45)), flock_r=[(0, 0, 0, 0, "lin"), (28, 0, -120, 0, "lin")], **mini(28, 3), **{f"ctail{i}_r": osc(28, x=(5, .6), y=(2, i * .1)) for i in range(7)})
    c("intro", 70, **hideC, court_s=[(0, .02, 1.3, .9), (12, .02, 1.3, .9), (22, .5, 1.1, .5, "out"), (30, 1.12, .92, 1.12, "out"), (38, 1, 1, 1)], court_r=[(0, 0, 540, 0), (32, 0, 0, 0, "out")], court_p=[(0, 0, -22, 0), (24, 0, -6, 0), (32, 0, 1, 0, "in"), (40, 0, 0, 0)], armR_r=[(36, 0, 0, 0), (46, -92, 0, 34, "out"), (56, -90, 0, 34), (70, 0, 0, 0)], head_r=[(0, 40, 0, 0), (40, 34, 0, 0), (50, -6, 0, 0, "over"), (70, 0, 0, 0)], flock_s=[(0, .1, .1, .1), (34, .1, .1, .1), (50, 1, 1, 1, "over")], **fo([(0, 0), (44, 0), (49, 15, "out"), (60, 15), (68, 0, "in")]))
    c("fan", 50, court_r=[(0, 0, 0, 0), (8, -4, -36, 0), (12, 8, 40, 0, "in"), (18, 2, 46, 0), (22, 8, -40, 0, "in"), (29, -12, -20, 0), (36, 18, 20, 0, "in"), (50, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (12, 0, 0, -4, "in"), (22, 0, 0, -7, "in"), (29, 0, -5, -4), (36, 0, 1, -10, "in"), (50, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (8, -40, 20, 70), (12, -76, -50, 0, "in"), (18, -70, -60, -10), (22, -66, 40, 50, "in"), (29, -170, 0, 20), (36, -34, -10, 0, "in"), (50, 0, 0, 0)], foreR_r=[(0, 0, 0, 0), (8, -40, 0, 0), (12, 0, 0, 0, "in"), (29, -30, 0, 0), (36, 0, 0, 0, "in")], armL_r=[(0, 0, 0, 0), (12, 20, 0, -30), (29, -40, 0, -50), (50, 0, 0, 0)], **fo([(0, 0), (7, 13, "out"), (38, 13), (48, 0, "in")]), head_r=[(0, 0, 0, 0), (12, 0, -22, 0), (22, 0, 22, 0), (36, 10, 0, 0), (50, 0, 0, 0)])
    c("blades", 46, court_r=[(0, 0, 0, 0), (13, -10, -44, 0, "out"), (18, 10, 30, 0, "in"), (24, -6, 40, 0), (30, 8, -30, 0, "in"), (46, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (13, -60, 40, 84, "out"), (18, -90, -56, 10, "in"), (24, -80, -60, 0), (30, -80, 50, 60, "in"), (46, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (13, 0, -2.5, 2), (18, 0, 0, -2, "in"), (46, 0, 0, 0)], **fo([(0, 0), (8, 15, "out"), (34, 15), (44, 0, "in")]))
    c("blink", 42, court_s=[(0, 1, 1, 1), (6, 1.25, .8, 1.25), (10, .02, 1.5, .02, "in"), (14, .02, 1.5, .02), (18, 1.1, .95, 1.1, "out"), (22, 1, 1, 1)], court_r=[(0, 0, 0, 0), (10, 0, 540, 0, "in"), (14, 0, 540, 0), (18, 0, 690, 0, "out"), (22, 10, 760, 0, "in"), (42, 0, 720, 0)], armR_r=[(14, 0, 0, 0), (18, -130, 0, 50, "out"), (22, -50, -40, 0, "in"), (28, -46, -44, 0), (42, 0, 0, 0)], **fo([(12, 0), (17, 14, "out"), (30, 14), (40, 0, "in")]), flock_s=[(0, 1, 1, 1), (10, .1, .1, .1, "in"), (16, .1, .1, .1), (30, 1, 1, 1, "out")])
    w3 = lambda ks: {f"cw{n}{i}_r": [(t, 0, sg * y, sg * z * (1 - .15 * i), *e) for t, y, z, *e in ks] for n, sg in (("L", -1), ("R", 1)) for i in range(3)}
    c("cdive", 62, hull_r=[(0, 0, 0, 0), (13, -40, 0, 0, "out"), (18, 34, 0, 0, "in"), (30, 6, 0, 20), (42, -18, 0, 0), (62, 0, 0, 0)], neck0_r=[(0, 0, 0, 0), (13, -20, 0, 0), (18, 44, 0, 0, "in"), (40, 40, 0, 0), (62, 0, 0, 0)], neck2_r=[(0, 0, 0, 0), (18, 26, 0, 0), (40, 24, 0, 0), (62, 0, 0, 0)], neck4_r=[(0, 0, 0, 0), (18, -36, 0, 0), (40, -34, 0, 0), (62, 0, 0, 0)], **w3([(0, 0, 0), (13, 0, 34, "out"), (18, -22, -12, "in"), (40, -22, -8), (48, 0, 30, "out"), (62, 0, 0)]))
    c("storm", 74, hull_p=[(0, 0, 0, 0), (16, 0, -12, 0, "out"), (60, 0, -12, 0), (74, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (16, -22, 0, 0), (60, -20, 1080, 0), (74, 0, 1080, 0)], neck1_r=[(0, 0, 0, 0), (16, -24, 0, 0), (60, -20, 0, 0), (74, 0, 0, 0)], neck4_r=[(0, 0, 0, 0), (16, -26, 0, 0), (60, -26, 0, 0), (74, 0, 0, 0)], **w3([(0, 0, 0)] + [(8 + i * 5, 0, (32, -26)[i % 2]) for i in range(11)] + [(74, 0, 0)]))
    c("gust", 54, hull_r=[(0, 0, 0, 0), (12, 14, 0, 0), (18, -24, 0, 0), (40, -22, 0, 0), (54, 0, 0, 0)], hull_p=[(0, 0, 0, 0), (12, 0, -4, 0), (40, 0, -4, 0), (54, 0, 0, 0)], neck0_r=[(0, 0, 0, 0), (18, 26, 0, 0), (40, 24, 0, 0), (54, 0, 0, 0)], **w3([(0, 0, 0), (12, 20, 40, "out"), (17, -34, -26, "in"), (23, 20, 38), (28, -34, -26, "in"), (34, 20, 38), (39, -34, -26, "in"), (54, 0, 0)]))
    c("phase", 70, hull_p=[(0, 0, 0, 0), (14, 0, -4, 0), (22, 0, -8, 0), (30, 0, -8, 0), (44, 0, -10, 0, "out"), (70, 0, 0, 0)], hull_r=[(0, 0, 0, 0), (22, 0, 900, 0, "in"), (32, 0, 1440, 0, "lin"), (46, 0, 1800, 0, "out")], hull_s=[(0, 1, 1, 1), (10, 1.15, .85, 1.15), (21, .30, .30, .30, "in"), (26, .28, .28, .28), (40, 1.15, 1.15, 1.15, "out"), (50, 1, 1, 1)], neck0_r=[(30, 30, 0, 0), (46, -26, 0, 0, "over"), (58, -20, 0, 0), (70, 0, 0, 0)], neck4_r=[(30, 0, 0, 0), (46, -30, 0, 0, "over"), (60, -20, 0, 0), (70, 0, 0, 0)], **w3([(26, 0, 60), (42, 0, -10, "out"), (50, 0, 24), (58, 0, -8), (70, 0, 0)]))
    c("down", 80, hull_p=[(0, 0, 0, 0), (9, 0, 2.6, 0, "in"), (62, 0, 2.6, 0), (80, 0, 0, 0)], court_r=[(0, 0, 0, 0), (9, 18, 0, -8, "in"), (62, 18, 0, -8), (80, 0, 0, 0)], head_r=[(0, 0, 0, 0), (10, 36, 0, 12), (62, 38, 0, 12), (80, 0, 0, 0)], armR_r=[(0, 0, 0, 0), (10, 10, 0, 14), (62, 10, 0, 14), (80, 0, 0, 0)], court_s=[(0, 1, 1, 1), (9, 1.08, .86, 1.08, "in"), (62, 1.08, .86, 1.08), (80, 1, 1, 1)], neck0_r=[(0, 0, 0, 0), (12, 50, 0, 10), (62, 52, 0, 10), (80, 0, 0, 0)], neck2_r=[(0, 0, 0, 0), (12, 34, 0, 0), (62, 34, 0, 0), (80, 0, 0, 0)], crane_r=[(0, 0, 0, 0), (12, 4, 0, 12), (62, 4, 0, 12), (80, 0, 0, 0)], crane_p=[(0, 0, 0, 0), (12, 0, 12, 0, "in"), (62, 0, 12, 0), (80, 0, 0, 0)], **w3([(0, 0, 0), (12, 0, -10), (62, 0, -10), (80, 0, 0)]))
    c("death", 90, hull_p=[(0, 0, 0, 0), (12, 0, -12, 0, "out"), (70, 0, 8, 0, "io"), (90, 0, 14, 0)], hull_r=[(0, 0, 0, 0), (12, -30, 0, 0), (28, 10, 120, 24), (46, -8, 260, -24), (64, 8, 380, 20), (90, 0, 480, 0)], hull_s=[(0, 1, 1, 1), (50, 1, 1, 1), (72, .7, .5, .7), (90, .05, .02, .05, "in")], neck0_r=[(0, 0, 0, 0), (12, -40, 0, 0), (40, 50, 0, 0), (90, 60, 0, 0)], neck4_r=[(12, -30, 0, 0), (40, 40, 0, 0)], **w3([(0, 0, 0), (12, 0, 40, "out"), (28, 0, -10), (46, 0, 26), (64, 0, -10), (90, 0, 70)]))


CLIPS = dict(bell_warden=clips_bell, kiln_crab=clips_crab, loom_shade=clips_loom, lantern_ray=clips_ray, storm_orrery=clips_orrery, paper_regent=clips_paper)


TMP = os.path.join(tempfile.gettempdir(), "relics")
BOSSES = dict(bell_warden=bell_warden, kiln_crab=kiln_crab, loom_shade=loom_shade, lantern_ray=lantern_ray, storm_orrery=storm_orrery, paper_regent=paper_regent, props=props, relics=relics)


def one(a):
    sid, prev = a; b = BOSSES[sid](); CLIPS.get(sid, lambda b: 0)(b); r = b.build(OUT if sid != "relics" else TMP); icons(sid, b)
    if prev:
        w = [b.render(620, *v) for v in ((30, 12), (0, 5), (150, 14), (90, 5))]; im = Image.new("RGB", (1240, 1240))
        for i, q in enumerate(w): im.paste(q, (i % 2 * 620, i // 2 * 620))
        im.save(f"{prev}/{sid}.png")
    return r


if __name__ == "__main__":
    av = sys.argv[1:]; prev = av.pop(av.index("--preview") + 1) if "--preview" in av else None; ids = [a for a in av if not a.startswith("--")] or list(BOSSES); av = [a for a in av if a != "--preview"]
    for o in (OUT, TMP): [os.makedirs(f"{o}/{d}", exist_ok=True) for d in ("bosses", "textures/entity/boss")]
    with Pool(4) as p:
        for r in p.imap_unordered(one, [(i, prev) for i in ids]): print(r)
