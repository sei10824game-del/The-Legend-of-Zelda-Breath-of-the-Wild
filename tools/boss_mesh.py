"""Mesh, material and light-baking toolkit for the original bosses (see gen_bosses.py).

Everything is authored in rest-pose model space: 16 units = 1 block before the species scale, y points DOWN, the ground is
y=24 and the front is -z. Bones are plain pivots without rest rotation, so vertices can be bound to any bone directly.
"""
import json, math, struct, zlib
import numpy as np
from PIL import Image

D = 4  # texture pixels per model unit


def hx(s): return np.array([int(s[i:i + 2], 16) for i in (1, 3, 5)], float) / 255
def mix(a, b, t):
    t = np.asarray(t, float)
    return a + (b - a) * (t[..., None] if t.ndim else t)
def sat(x): return np.clip(x, 0, 1)
def step(a, b, x): t = sat((x - a) / (b - a)); return t * t * (3 - 2 * t)
def rotm(rx=0, ry=0, rz=0):  # degrees, applied x then y then z (same order as ModelPart)
    a, b, c = (math.radians(v) for v in (rx, ry, rz))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


# ---------------------------------------------------------------- noise in 3D, so textures run seamlessly over neighbouring faces
_perm = np.random.RandomState(7).permutation(4096).astype(np.int64)
_val = np.random.RandomState(8).rand(4096)
def _h(i, j, k, s): return _perm[(_perm[(_perm[(i + s * 17) & 4095] + j) & 4095] + k) & 4095]
def vnoise(P, f=1.0, s=0):
    Q = np.asarray(P) * f + 512.3; I = np.floor(Q).astype(np.int64); F = Q - I; F = F * F * (3 - 2 * F); r = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                w = (F[..., 0] if a else 1 - F[..., 0]) * (F[..., 1] if b else 1 - F[..., 1]) * (F[..., 2] if c else 1 - F[..., 2])
                r = r + w * _val[_h(I[..., 0] + a, I[..., 1] + b, I[..., 2] + c, s)]
    return r
def fbm(P, f=1.0, s=0, o=4):
    r = 0; a = .5; n = 0
    for i in range(o): r = r + a * vnoise(P, f, s + i); n += a; a *= .5; f *= 2.03
    return r / n
def worley(P, f=1.0, s=0):  # distance to nearest and second nearest cell point, id of the cell
    Q = np.asarray(P) * f + 512.3; I = np.floor(Q).astype(np.int64); F = Q - I
    d1 = np.full(F.shape[:-1], 9.); d2 = d1.copy(); cid = np.zeros(F.shape[:-1])
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            for c in (-1, 0, 1):
                h = _h(I[..., 0] + a, I[..., 1] + b, I[..., 2] + c, s)
                q = np.stack([a + _val[h], b + _val[(h + 101) & 4095], c + _val[(h + 977) & 4095]], -1) - F
                d = np.sqrt((q ** 2).sum(-1)); m = d < d1
                d2 = np.where(m, d1, np.minimum(d2, d)); cid = np.where(m, _val[(h + 333) & 4095], cid); d1 = np.where(m, d, d1)
    return d1, d2, cid


class Ctx:  # what a material sees: unit coordinates U,V on the patch, rest position P, normal N, distance to the patch border E
    pass


class Boss:
    def __init__(s, sid, atlas=(256, 256)):
        s.id = sid; s.atlas = atlas; s.bones = {"root": (None, (0., 24., 0.))}; s.tiles = []; s.quads = []; s.clips = {}; s.meta = dict(legs=[], chains=[]); s.ao_far = 14; s.keys = {}; s.form = 0

    def bone(s, n, p, *at): s.bones[n] = (p, tuple(float(v) for v in at)); return n

    # ---- the one primitive: a parametric patch f(u,v), subdivided at us/vs, textured by one atlas tile
    def patch(s, f, us, vs, W, H, mat, bone, smooth="", ref=None, edge=False, key=None, uv0=(0, 0), ao=True, **o):
        us, vs = np.asarray(us, float), np.asarray(vs, float)
        W, H = max(.5, W), max(.5, H)
        if key is not None and key in s.keys: ti = s.keys[key]
        else:
            ti = len(s.tiles); s.tiles.append(dict(f=f, W=W, H=H, mat=mat, edge=edge, uv0=uv0, o=o, ref=ref, ao=ao, form=s.form))
            if key is not None: s.keys[key] = ti
        UU, VV = np.meshgrid(us, vs); G = f(UU, VV); e = 1e-3
        du = f(np.minimum(UU + e, 1), VV) - f(np.maximum(UU - e, 0), VV); dv = f(UU, np.minimum(VV + e, 1)) - f(UU, np.maximum(VV - e, 0))
        for j in range(len(vs) - 1):
            for i in range(len(us) - 1):
                ix = [(j, i), (j, i + 1), (j + 1, i + 1), (j + 1, i)]
                p = np.array([G[a] for a in ix]); d1, d2 = p[2] - p[0], p[3] - p[1]; n = np.cross(d1, d2); L = np.linalg.norm(n)
                if L < 1e-6: continue
                n = n / L; N = []
                for a in ix:
                    m = n
                    if smooth:
                        tu = du[a] if "u" in smooth else (p[1] - p[0] if np.linalg.norm(p[1] - p[0]) > 1e-6 else p[2] - p[3])
                        tv = dv[a] if "v" in smooth else (p[3] - p[0] if np.linalg.norm(p[3] - p[0]) > 1e-6 else p[2] - p[1])
                        m = np.cross(tu, tv); l = np.linalg.norm(m); m = m / l if l > 1e-9 else n
                        if m @ n < 0: m = -m
                    N.append(m)
                N = np.array(N); c = p.mean(0); r = ref(c) if callable(ref) else ref
                if (n @ (c - np.asarray(r)) if r is not None else -n[1] - 1e-3 * n[2]) < 0: N = -N
                b = [bone(us[a[1]], vs[a[0]]) if callable(bone) else bone for a in ix]
                s.quads.append((p, N, b, ti, [(us[a[1]], vs[a[0]]) for a in ix]))
        return ti

    def box(s, bone, c, size, mat, rot=(0, 0, 0), t=(1, 1), bt=(1, 1), bev=0., only=None, key=None, piv=None, **o):
        """box centred at c; t / bt scale its top (-y) / bottom face, bev chamfers the edges, piv = rotate about this point instead."""
        c = np.array(c, float); hs = np.array(size, float) / 2; R = rotm(*rot); piv = c if piv is None else np.array(piv, float)
        def g(q):
            q = np.asarray(q, float); k = (q[..., 1] + hs[1]) / max(1e-6, 2 * hs[1])
            x = q[..., 0] * (t[0] + (bt[0] - t[0]) * k); z = q[..., 2] * (t[1] + (bt[1] - t[1]) * k)
            return (np.stack([x, q[..., 1], z], -1) + c - piv) @ R.T + piv
        def quad(a, b_, c_, d, **kw):
            a, b_, c_, d = (g(np.array(v, float)) for v in (a, b_, c_, d))
            def f(u, v):
                u, v = np.asarray(u)[..., None], np.asarray(v)[..., None]
                return (a * (1 - u) + b_ * u) * (1 - v) + (d * (1 - u) + c_ * u) * v
            W = max(np.linalg.norm(b_ - a), np.linalg.norm(c_ - d)); H = max(np.linalg.norm(d - a), np.linalg.norm(c_ - b_))
            s.patch(f, [0, 1], [0, 1], W, H, mat, bone, ref=g(np.zeros(3)), **{**o, **kw})
        X, Y, Z = hs; e = min(bev, .45 * min(size)); x, y, z = X - e, Y - e, Z - e
        fc = dict(front=[(-x, -y, -Z), (x, -y, -Z), (x, y, -Z), (-x, y, -Z)], back=[(x, -y, Z), (-x, -y, Z), (-x, y, Z), (x, y, Z)], left=[(X, -y, -z), (X, -y, z), (X, y, z), (X, y, -z)],
                  right=[(-X, -y, z), (-X, -y, -z), (-X, y, -z), (-X, y, z)], top=[(-x, -Y, z), (x, -Y, z), (x, -Y, -z), (-x, -Y, -z)], bottom=[(-x, Y, -z), (x, Y, -z), (x, Y, z), (-x, Y, z)])
        for n, q in fc.items():
            if only and n not in only: continue
            quad(*q, edge=True, face=n, key=None if key is None else (key, n))
        if e > 0 and not only:
            k = 0
            for a, b_, C in ((0, 1, 2), (1, 2, 0), (2, 0, 1)):  # 12 chamfers, running along axis C
                for sa in (-1, 1):
                    for sb in (-1, 1):
                        def pt(on_a, sc):
                            q = [0, 0, 0]; q[a] = sa * (hs[a] if on_a else hs[a] - e); q[b_] = sb * (hs[b_] - e if on_a else hs[b_]); q[C] = sc * (hs[C] - e); return q
                        quad(pt(1, -1), pt(1, 1), pt(0, 1), pt(0, -1), worn=1, key=None if key is None else (key, "e", k)); k += 1
            for sx in (-1, 1):
                for sy in (-1, 1):
                    for sz in (-1, 1): quad((sx * X, sy * y, sz * z), (sx * x, sy * Y, sz * z), (sx * x, sy * y, sz * Z), (sx * x, sy * y, sz * Z), worn=1, key=("corner", id(mat)))

    def lathe(s, bone, prof, n, mat, at=(0, 0, 0), rot=(0, 0, 0), sq=(1, 1), arc=(0, 360), smooth="u", star=0., turn=0., **o):
        """revolve [(radius, y), ...] about the local y axis; star > 0 pleats it (alternating radii)."""
        pr = np.array(prof, float); L = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(pr, axis=0).T))]); T = L / L[-1]; R = rotm(*rot); at = np.array(at, float)
        def f(u, v):
            u, v = np.broadcast_arrays(np.asarray(u, float), np.asarray(v, float)); r, y = np.interp(v, T, pr[:, 0]), np.interp(v, T, pr[:, 1])
            if star:
                k = u * n; tri = np.abs((k % 2) - 1); r = r * (1 - star * tri)
            a = np.radians(arc[0] + (arc[1] - arc[0]) * u + turn); return np.stack([np.sin(a) * r * sq[0], y, -np.cos(a) * r * sq[1]], -1) @ R.T + at
        W = 2 * math.pi * pr[:, 0].max() * max(sq) * (arc[1] - arc[0]) / 360
        inner = np.array([0, pr[:, 1].mean(), 0])
        def ref(c):
            q = (c - at) @ R; return np.array([0, np.clip(q[1], pr[:, 1].min() + .01, pr[:, 1].max() - .01), 0]) @ R.T + at if o.get("axisref", True) else inner @ R.T + at
        o.pop("axisref", None)
        flat_ends = [i for i in (0, len(pr) - 1)]
        return s.patch(f, np.linspace(0, 1, n + 1), T, W, L[-1], mat, bone, smooth=smooth, ref=ref, rings=T * L[-1], **o)

    def ball(s, bone, c, r, mat, n=10, m=6, sq=(1, 1), sy=1., smooth="uv", rot=(0, 0, 0), cut=(0, 1), **o):
        th = np.linspace(math.pi * cut[0], math.pi * cut[1], m + 1)
        return s.lathe(bone, [(max(1e-3, r * math.sin(a)), -r * sy * math.cos(a)) for a in th], n, mat, at=c, rot=rot, sq=sq, smooth=smooth, **o)

    def torus(s, bone, c, R0, sec, n, mat, rot=(0, 0, 0), smooth="u", arc=(0, 360), **o):
        """sweep the closed cross-section [(dr, dy), ...] round a circle."""
        sc = np.array(list(sec) + [sec[0]], float); L = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(sc, axis=0).T))]); T = L / L[-1]; M = rotm(*rot); c = np.array(c, float)
        def f(u, v):
            u, v = np.broadcast_arrays(np.asarray(u, float), np.asarray(v, float)); r, y = R0 + np.interp(v, T, sc[:, 0]), np.interp(v, T, sc[:, 1])
            a = np.radians(arc[0] + (arc[1] - arc[0]) * u); return np.stack([np.sin(a) * r, y, -np.cos(a) * r], -1) @ M.T + c
        def ref(p):
            q = (p - c) @ M; a = math.atan2(q[0], -q[2]); return np.array([math.sin(a) * (R0 + sc[:-1, 0].mean()), sc[:-1, 1].mean(), -math.cos(a) * (R0 + sc[:-1, 0].mean())]) @ M.T + c
        return s.patch(f, np.linspace(0, 1, n + 1), T, 2 * math.pi * R0 * (arc[1] - arc[0]) / 360, L[-1], mat, bone, smooth=smooth, ref=ref, rings=T * L[-1], **o)

    def tube(s, bone, pts, rad, mat, n=6, smooth="u", flat=1., cap=True, **o):
        """skin a polyline; bone may be a list with one bone per point, which makes the tube bend smoothly. flat squashes the section."""
        P = np.array(pts, float); r = np.broadcast_to(np.asarray(rad, float), (len(P),)).copy(); T = np.gradient(P, axis=0); T /= np.linalg.norm(T, axis=1)[:, None]
        a = np.array([0, 0, 1.]) if abs(T[0][2]) < .9 else np.array([1., 0, 0]); A = []
        for t in T: a = a - t * (a @ t); a = a / np.linalg.norm(a); A.append(a)
        A = np.array(A); Bn = np.cross(T, A); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))]); V = L / L[-1]
        if cap: r[-1] = max(r[-1], 1e-3)
        def f(u, v):
            u, v = np.broadcast_arrays(np.asarray(u, float), np.asarray(v, float)); I = lambda X: np.stack([np.interp(v, V, X[:, k]) for k in range(3)], -1)
            th = u * 2 * math.pi; rr = np.interp(v, V, r)[..., None]; return I(P) + rr * (I(A) * np.cos(th)[..., None] * flat + I(Bn) * np.sin(th)[..., None])
        def ref(c): return P[np.argmin(((P - c) ** 2).sum(1))] if len(P) > 2 else P[0] + (P[-1] - P[0]) * np.clip((c - P[0]) @ (P[-1] - P[0]) / ((P[-1] - P[0]) ** 2).sum(), 0, 1)
        b = bone if isinstance(bone, str) else (lambda u, v: bone[int(np.argmin(np.abs(V - v)))])
        return s.patch(f, np.linspace(0, 1, n + 1), V, 2 * math.pi * r.max(), L[-1], mat, b, smooth=smooth, ref=ref, rings=V * L[-1], **o)

    def quad4(s, bone, a, b, c, d, mat, ref=None, **o):  # free quad (d == c makes a triangle); bone may be 4 bones, one per corner
        a, b, c, d = (np.array(v, float) for v in (a, b, c, d))
        def f(u, v): u, v = np.asarray(u)[..., None], np.asarray(v)[..., None]; return (a * (1 - u) + b * u) * (1 - v) + (d * (1 - u) + c * u) * v
        bn = bone if isinstance(bone, str) else (lambda u, v: bone[(1 if u > .5 else 0) if v < .5 else (2 if u > .5 else 3)])
        return s.patch(f, [0, 1], [0, 1], max(np.linalg.norm(b - a), np.linalg.norm(c - d)), max(np.linalg.norm(d - a), np.linalg.norm(c - b)), mat, bn, ref=ref, edge=True, **o)

    def sheet(s, bone, f, nu, nv, W, H, mat, smooth="uv", ref=None, **o): return s.patch(f, np.linspace(0, 1, nu + 1), np.linspace(0, 1, nv + 1), W, H, mat, bone, smooth=smooth, ref=ref, **o)

    def leg(s, thigh, shin, tip, foot=None, group=0): s.meta["legs"].append(dict(thigh=thigh, shin=shin, foot=foot, tip=[float(v) for v in tip], group=group))  # two-bone IK chain
    def chain(s, bones, stiff=.18, damp=.80, drag=1., sway=1.): s.meta["chains"].append(dict(bones=bones, stiff=stiff, damp=damp, drag=drag, sway=sway))  # springs that lag behind the body

    # ---------------------------------------------------------------- clips: degrees / units, keys (t, x, y, z[, ease])
    def clip(s, name, length, loop=False, **tracks):
        out = {}
        for k, v in tracks.items():
            b, _, ch = k.rpartition("_"); assert ch in "rps" and b, k
            for one in b.split("__"):
                assert one in s.bones, (s.id, name, one)
                out.setdefault(one, {})[ch] = [[float(q[0])] + [round(math.radians(x), 4) if ch == "r" else float(x) for x in q[1:4]] + [{"io": 0, "in": 1, "out": 2, "over": 3, "lin": 4, "hold": 5}[q[4] if len(q) > 4 else "io"]] for q in v]
        s.clips[name] = dict(len=length, loop=loop, tracks=out)

    # ---------------------------------------------------------------- bake + export
    def pack(s):
        W, H = s.atlas; it = []
        for t in s.tiles:
            k = min(1, (W - 1) / t["W"], (H - 1) / t["H"], t["o"].get("res", 1)); t["px"] = (max(2, int(round(t["W"] * D * k))), max(2, int(round(t["H"] * D * k)))); it.append(t)
        it.sort(key=lambda t: (-t["px"][1], -t["px"][0])); x = y = row = 0
        for t in it:
            w, h = t["px"][0] + 2, t["px"][1] + 2
            if x + w > W * D: x, y, row = 0, y + row, 0
            t["at"] = (x + 1, y + 1); x += w; row = max(row, h)
        if y + row > H * D: raise SystemExit(f"{s.id}: atlas overflow {y + row} > {H * D}")
        s.used = (y + row) / (H * D)

    def bake_ao(s, dirs=40):
        for k in sorted({t["form"] for t in s.tiles}): s._bake(k, dirs)   # alternative bodies of a shape-shifter do not shade each other

    def _bake(s, form, dirs):
        tr = []; tiles = [t for t in s.tiles if t["form"] == form]
        for p, _, _, ti, _ in s.quads:
            if s.tiles[ti]["ao"] and s.tiles[ti]["form"] in (0, form): tr += [p[[0, 1, 2]], p[[0, 2, 3]]]
        T = np.array(tr); v0, e1, e2 = T[:, 0], T[:, 1] - T[:, 0], T[:, 2] - T[:, 0]
        for t in tiles:
            w, h = min(24, max(2, int(t["W"] / 2) + 1)), min(24, max(2, int(t["H"] / 2) + 1)); u, v = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
            t["ag"] = (w, h); t["ap"], t["an"] = s._surf(t, u, v)
        O = np.concatenate([(t["ap"] + t["an"] * .25).reshape(-1, 3) for t in tiles]); N = np.concatenate([t["an"].reshape(-1, 3) for t in tiles])
        g = (1 + 5 ** .5) / 2; k = np.arange(dirs) + .5; ph = np.arccos(1 - 2 * k / dirs); th = 2 * math.pi * k / g; occ = np.zeros(len(O)); tot = np.zeros(len(O))
        for d in np.stack([np.cos(th) * np.sin(ph), np.sin(th) * np.sin(ph), np.cos(ph)], -1):
            cs = N @ d; m = np.where(cs > .05)[0]
            if not len(m): continue
            h = np.cross(d, e2); det = (e1 * h).sum(1); ok = np.abs(det) > 1e-9; inv = 1 / det[ok]; H, E1, E2, V0 = h[ok], e1[ok], e2[ok], v0[ok]
            Au = H * inv[:, None]; cu = -(V0 * Au).sum(1)                                  # u, v and t are linear in the ray origin
            Av = np.cross(E1, d) * inv[:, None]; Av = -np.cross(d, E1) * inv[:, None]; cv = -(V0 * Av).sum(1)
            nn = np.cross(E1, E2); At = nn * inv[:, None]; ct = -(V0 * At).sum(1)
            for q in np.array_split(m, max(1, len(m) * len(inv) // 12_000_000 + 1)):
                o = O[q].astype(np.float32); u = o @ Au.T.astype(np.float32) + cu; v = o @ Av.T.astype(np.float32) + cv; t = o @ At.T.astype(np.float32) + ct
                hit = np.where((u >= 0) & (v >= 0) & (u + v <= 1) & (t > .02) & (t < s.ao_far), 1 - t / s.ao_far, 0).max(1)
                if d[1] > 0: hit = np.maximum(hit, sat(1 - (24 - o[:, 1]) / max(.05, d[1]) / s.ao_far) * .7)  # the ground
                occ[q] += cs[q] * hit
            tot[m] += cs[m]
        a = 1 - occ / np.maximum(tot, 1e-6); i = 0
        for t in tiles: w, h = t["ag"]; t["ao_"] = a[i:i + w * h].reshape(h, w); i += w * h

    def _surf(s, t, u, v):
        f = t["f"]; e = 2e-3; p = f(u, v); n = np.cross(f(np.minimum(u + e, 1), v) - f(np.maximum(u - e, 0), v), f(u, np.minimum(v + e, 1)) - f(u, np.maximum(v - e, 0)))
        l = np.linalg.norm(n, axis=-1, keepdims=True); n = n / np.maximum(l, 1e-12); r = t["ref"]
        if r is not None:
            c = p.reshape(-1, 3); rr = np.array([r(q) for q in c]).reshape(p.shape) if callable(r) else np.asarray(r); n = np.where(((n * (p - rr)).sum(-1) < 0)[..., None], -n, n)
        else: n = np.where((n[..., 1] + 1e-3 * n[..., 2] > 0)[..., None], -n, n)
        return p, n

    def paint(s):
        W, H = s.atlas; img = np.zeros((H * D, W * D, 4)); glow = np.zeros((H * D, W * D, 3))
        for k, t in enumerate(s.tiles):
            w, h = t["px"]; u, v = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h); c = Ctx(); c.o = t["o"]; c.W, c.H = t["W"], t["H"]; c.U, c.V = u * c.W + t["uv0"][0], v * c.H + t["uv0"][1]; c.u, c.v = u, v; c.P, c.N = s._surf_fast(t, u, v)
            c.E = np.minimum(np.minimum(u, 1 - u) * c.W, np.minimum(v, 1 - v) * c.H) if t["edge"] else np.full(u.shape, 9.); c.rng = np.random.RandomState(zlib.crc32(f"{s.id}{k}".encode())); c.seed = k
            r = t["mat"](c); r = r if isinstance(r, tuple) else (r, None, None); rgb, gl, al = (list(r) + [None, None])[:3]
            ag = Image.fromarray(np.pad(t["ao_"], 1, "edge").astype(np.float32)); aw, ah = t["ag"]; ao = np.asarray(ag.resize(((aw + 2) * 8, (ah + 2) * 8), Image.BICUBIC)); ao = np.asarray(Image.fromarray(ao[8:-8, 8:-8]).resize((w, h), Image.BILINEAR)); ao = sat(ao)
            lit = .30 + .78 * ao ** 1.15; rgb = rgb * mix(np.array([.78, .84, 1.05]), np.array([1.02, 1.0, .97]), ao) * lit[..., None]   # occluded areas drift to blue
            if "worn" in t["o"]: rgb = rgb * 1.16 + .02
            if gl is not None: rgb = np.maximum(rgb, gl * .85)
            tile = np.dstack([sat(rgb), np.ones((h, w)) if al is None else al]); gt = np.zeros((h, w, 3)) if gl is None else sat(gl)
            if al is not None: gt = gt * (al > .5)[..., None]
            x, y = t["at"]; img[y - 1:y + h + 1, x - 1:x + w + 1] = np.pad(tile, ((1, 1), (1, 1), (0, 0)), "edge"); glow[y - 1:y + h + 1, x - 1:x + w + 1] = np.pad(gt, ((1, 1), (1, 1), (0, 0)), "edge")
        s.img, s.glow = img, glow

    def _surf_fast(s, t, u, v):
        gw, gh = min(48, u.shape[1]), min(48, u.shape[0]); a, b = np.meshgrid((np.arange(gw) + .5) / gw, (np.arange(gh) + .5) / gh); p, n = s._surf(t, a, b)
        if (gw, gh) == u.shape[::-1]: return p, n
        up = lambda X: np.dstack([np.asarray(Image.fromarray(X[..., k].astype(np.float32)).resize(u.shape[::-1], Image.BILINEAR)) for k in range(3)])
        return t["f"](u, v), up(n)

    def save(s, base):
        W, H = s.atlas; names = list(s.bones); ix = {n: i for i, n in enumerate(names)}
        def png(a, p): Image.fromarray((sat(a) * 255 + .5).astype(np.uint8)).save(p, optimize=True)
        im = s.img.copy(); im[..., 3] = np.where(im[..., 3] > .5, 1, 0); png(im, f"{base}/textures/entity/boss/{s.id}.png")
        ga = s.glow.max(-1); png(np.dstack([s.glow, (ga > .02).astype(float)]), f"{base}/textures/entity/boss/{s.id}_glow.png")
        with open(f"{base}/bosses/{s.id}.mesh", "wb") as fo:  # big endian for DataInputStream: bones, then per vertex bone + 8 floats
            fo.write(struct.pack(">i", len(names)))
            for n in names:
                p, at = s.bones[n]; b = n.encode(); fo.write(struct.pack(">H", len(b)) + b + struct.pack(">i3f", -1 if p is None else ix[p], *at))
            fo.write(struct.pack(">i", len(s.quads)))
            for p, N, b, ti, uv in s.quads:
                t = s.tiles[ti]; (x, y), (w, h) = t["at"], t["px"]
                for q in range(4):
                    o = s.bones[b[q]][1]; fo.write(struct.pack(">h8f", ix[b[q]], *(p[q] - np.array(o)), *N[q], (x + uv[q][0] * w) / (W * D), (y + uv[q][1] * h) / (H * D)))
        json.dump(dict(s.meta, clips=s.clips), open(f"{base}/bosses/{s.id}.json", "w"), separators=(",", ":"))

    def build(s, base): s.pack(); s.bake_ao(); s.paint(); s.save(base); return f"{s.id}: {len(s.quads)} quads, {len(s.bones)} bones, {len(s.clips)} clips, atlas {s.used:.0%}"

    # ---------------------------------------------------------------- offline preview (z-buffer), so shapes can be judged without starting the game
    def pose(s, clip=None, t=0, extra=None):
        M = {}
        for n, (p, at) in s.bones.items():
            m = np.eye(4); o = np.array(at) - (np.array(s.bones[p][1]) if p else 0); r = np.zeros(3); sc = np.ones(3)
            tr = s.clips[clip]["tracks"].get(n, {}) if clip else {}
            if "p" in tr: o = o + ev(tr["p"], t)
            if "r" in tr: r = r + ev(tr["r"], t)
            if "s" in tr: sc = ev(tr["s"], t)
            if extra and n in extra: r = r + np.radians(extra[n])
            m[:3, :3] = rotm(*np.degrees(r)) * sc; m[:3, 3] = o; M[n] = m if p is None else M[p] @ m
        return M
    def render(s, size=520, yaw=30, pitch=12, clip=None, t=0, zoom=1., center=None, extra=None, bg=(.55, .66, .82), hide=()):
        M = s.pose(clip, t, extra); tris = []
        for p, N, b, ti, uv in s.quads:
            if b[0] in hide: continue
            tl = s.tiles[ti]; (x, y), (w, h) = tl["at"], tl["px"]; q = np.array([(M[bb] @ np.append(pp - np.array(s.bones[bb][1]), 1))[:3] for pp, bb in zip(p, b)]); nn = np.array([M[bb][:3, :3] @ n for n, bb in zip(N, b)]); tx = np.array([(x + a * w, y + c * h) for a, c in uv])
            tris += [(q[[0, 1, 2]], nn[[0, 1, 2]], tx[[0, 1, 2]]), (q[[0, 2, 3]], nn[[0, 2, 3]], tx[[0, 2, 3]])]
        R = rotm(pitch, 0, 0) @ rotm(0, yaw, 0); A = np.concatenate([t_[0] for t_ in tris]) @ R.T
        lo, hi = np.percentile(A[:, :2], .2, 0), np.percentile(A[:, :2], 99.8, 0); ce = (lo + hi) / 2 if center is None else np.array(center); k = size * .92 / max(hi - lo) * zoom if center is None else zoom
        col = np.tile(np.array(bg, float), (size, size, 1)); zb = np.full((size, size), 1e9); L1, L2 = np.array([.2, -1, -.7]), np.array([-.2, -1, .7]); L1, L2 = L1 / np.linalg.norm(L1), L2 / np.linalg.norm(L2)
        for q, n, tx in tris:
            a = q @ R.T; sx = (a[:, 0] - ce[0]) * k + size / 2; sy = (a[:, 1] - ce[1]) * k + size / 2; x0, x1, y0, y1 = max(0, int(sx.min())), min(size - 1, int(sx.max()) + 1), max(0, int(sy.min())), min(size - 1, int(sy.max()) + 1)
            de = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
            if x1 < x0 or y1 < y0 or abs(de) < 1e-6: continue
            X, Y = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5); u = ((sy[1] - sy[2]) * (X - sx[2]) + (sx[2] - sx[1]) * (Y - sy[2])) / de; v = ((sy[2] - sy[0]) * (X - sx[2]) + (sx[0] - sx[2]) * (Y - sy[2])) / de; w = 1 - u - v
            z = u * a[0, 2] + v * a[1, 2] + w * a[2, 2]; m = (u >= -1e-6) & (v >= -1e-6) & (w >= -1e-6) & (z < zb[y0:y1 + 1, x0:x1 + 1])
            if not m.any(): continue
            T = (u[..., None] * tx[0] + v[..., None] * tx[1] + w[..., None] * tx[2])[m]; ix, iy = np.clip(T[:, 0].astype(int), 0, s.img.shape[1] - 1), np.clip(T[:, 1].astype(int), 0, s.img.shape[0] - 1); c = s.img[iy, ix]; ok = c[:, 3] > .5
            nn = u[m][:, None] * n[0] + v[m][:, None] * n[1] + w[m][:, None] * n[2]; nn /= np.maximum(np.linalg.norm(nn, axis=1, keepdims=True), 1e-9); li = np.minimum(1, .4 + .6 * (np.maximum(0, nn @ L1) + np.maximum(0, nn @ L2)))
            ys, xs = np.where(m); ys, xs = ys[ok] + y0, xs[ok] + x0; col[ys, xs] = sat(c[ok, :3] * li[ok, None] + s.glow[iy, ix][ok] * .9); zb[ys, xs] = z[m][ok]
        return Image.fromarray((sat(col) * 255).astype(np.uint8))


def ev(keys, t):
    if t <= keys[0][0]: return np.array(keys[0][1:4])
    for a, b in zip(keys, keys[1:]):
        if t < b[0]:
            u = (t - a[0]) / (b[0] - a[0]); e = b[4]
            u = [u * u * (3 - 2 * u), u ** 3, 1 - (1 - u) ** 3, 1 + 2.2 * (u - 1) ** 3 + 1.2 * (u - 1) ** 2, u, 0][int(e)]
            return np.array(a[1:4]) + (np.array(b[1:4]) - np.array(a[1:4])) * u
    return np.array(keys[-1][1:4])
