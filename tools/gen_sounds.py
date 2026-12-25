"""Synthesises the bosses' sounds (mono ogg + sounds.json). Usage: python3 tools/gen_sounds.py"""
import json, os, subprocess
import numpy as np

SR = 44100; OUT = os.path.join(os.path.dirname(__file__), "../src/main/resources/assets/hyrulecreatures"); rng = np.random.RandomState(3); pi2 = 2 * np.pi
def T(s): return np.arange(int(SR * s)) / SR
def noise(n): return rng.randn(n)
def band(x, lo, hi):  # brick-wall band with soft shoulders, in the frequency domain
    F = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); g = 1 / (1 + (lo / np.maximum(f, 1)) ** 6) / (1 + (f / hi) ** 6); return np.fft.irfft(F * g, len(x))
def env(t, a, d, p=1.): return np.minimum(1, t / a) * np.exp(-np.maximum(0, t - a) / d) ** p
def sweep(t, f0, f1, k=1.): u = t / t[-1]; f = f0 * (f1 / f0) ** (u ** k); return np.cumsum(f) / SR
def put(x, y, at, g=1.): i = int(at * SR); n = min(len(y), len(x) - i); x[i:i + n] += y[:n] * g; return x
def modes(t, f, parts):  # struck metal, wood, glass: (ratio, gain, decay)
    return sum(g * np.sin(pi2 * f * r * t + i) * np.exp(-t / d) for i, (r, g, d) in enumerate(parts))
def room(x, s=.9, g=.25, lp=3500):  # short exponential noise tail
    n = int(SR * s); ir = band(noise(n), 120, lp) * np.exp(-np.arange(n) / SR / (s / 5)); ir /= np.sqrt((ir ** 2).sum()); L = len(x) + n; return np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), L)[:len(x) + n // 2] * g + np.pad(x, (0, n // 2))
def growl(t, f0, f1, rough=28, form=((420, 1), (900, .6), (2300, .25)), breath=.25):  # voiced source through formants
    ph = sweep(t, f0, f1); s = 2 * ((ph + .02 * np.sin(pi2 * rough * t)) % 1) - 1; s *= 1 + .5 * np.sin(pi2 * rough * t + 2 * np.sin(pi2 * 3 * t)); n = noise(len(t)); return sum(g * band(s + breath * n, f * .75, f * 1.3) for f, g in form)

def toll():
    t = T(4.2); x = modes(t, 98, [(.5, .8, 2.2), (1, 1, 1.8), (1.19, .7, 1.3), (1.5, .5, 1.0), (2, .8, .9), (2.51, .35, .6), (3.01, .3, .45), (4.2, .22, .3), (5.4, .16, .2), (6.8, .1, .14)]); x *= 1 + .12 * np.sin(pi2 * 1.7 * t); return room(x + band(noise(len(t)), 200, 2600) * env(t, .002, .03) * 2.2, .9, .2)
def slam(): t = T(1.5); return room(np.sin(pi2 * sweep(t, 160, 36, .35)) * env(t, .003, .22) * 1.1 + band(noise(len(t)), 40, 900) * env(t, .002, .13) * 1.6 + band(noise(len(t)), 220, 1600) * env(t, .002, .09) * 3.2 + band(noise(len(t)), 900, 5000) * env(t, .02, .22) * (rng.rand(len(t)) > .985) * 5, .7, .3)
def step(): t = T(.5); return np.sin(pi2 * sweep(t, 130, 52, .4)) * env(t, .003, .08) + band(noise(len(t)), 90, 1500) * env(t, .003, .05) * 1.6 + band(noise(len(t)), 300, 2400) * env(t, .002, .03) * 2.4
def fall():
    t = T(2.4); x = put(np.zeros(len(t)), slam(), 0, 1.)
    for i in range(9): u = T(.3); put(x, modes(u, 180 + rng.rand() * 340, [(1, 1, .05), (2.3, .6, .03), (3.9, .4, .02)]) + band(noise(len(u)), 300, 3000) * env(u, .002, .03) * .7, .16 + i * .1 + rng.rand() * .08, .9 - i * .08)
    return x
def whoosh(): t = T(.75); u = t / t[-1]; n = noise(len(t)); w = np.exp(-((u - .42) / .17) ** 2); return (band(n, 250, 900) * w + band(n, 900, 3200) * np.exp(-((u - .46) / .10) ** 2) * .8) * 2
def flame():
    t = T(1.6); n = noise(len(t)); lfo = 1 + .5 * band(noise(len(t)), 4, 22) * 8; crack = band((rng.rand(len(t)) > .9992) * rng.randn(len(t)) * 20, 800, 7000); return (band(n, 60, 700) * 1.6 + band(n, 700, 3000) * .35) * lfo * np.minimum(1, t / .08) * np.minimum(1, (t[-1] - t) / .5) + crack * .8
def snap(): t = T(.45); return modes(t, 620, [(1, 1, .03), (1.7, .8, .022), (2.9, .6, .015), (4.4, .4, .01)]) + band(noise(len(t)), 1500, 8000) * env(t, .0007, .012) * 2 + np.sin(pi2 * sweep(t, 190, 80, .4)) * env(t, .002, .05)
def loom():
    x = np.zeros(int(SR * .95))
    for at, f, g in ((0, 420, 1), (.09, 300, .8), (.34, 520, .7), (.42, 330, 1), (.62, 420, .6)): u = T(.25); put(x, modes(u, f, [(1, 1, .035), (2.76, .6, .02), (5.4, .3, .01)]) + band(noise(len(u)), 700, 4000) * env(u, .001, .012), at, g)
    return room(x, .3, .15)
def thread(): t = T(.9); f = 330 * (1 + .25 * np.exp(-t / .05)); ph = np.cumsum(f) / SR; return sum(np.sin(pi2 * ph * k) * np.exp(-t / (.32 / k ** .7)) / k for k in range(1, 12)) * .7 + band(noise(len(t)), 2000, 9000) * env(t, .001, .03) * .8
def chime(): t = T(2.2); x = np.zeros(len(t)); [put(x, modes(T(1.8), f, [(1, 1, .7), (2.76, .5, .35), (5.4, .25, .16), (8.9, .12, .08)]), at, g) for at, f, g in ((0, 1046, 1), (.07, 1568, .7), (.15, 1318, .6), (.26, 2093, .4))]; return room(x, 1.0, .3, 9000)
def spark(): t = T(.8); g = np.repeat(rng.rand(len(t) // 180 + 1) ** 3, 180)[:len(t)]; return (band(noise(len(t)), 1200, 11000) * g * 2.4 + np.sign(np.sin(pi2 * 60 * t)) * band(noise(len(t)), 200, 2500) * .8) * env(t, .002, .2) + np.sin(pi2 * sweep(t, 170, 45, .4)) * env(t, .002, .1)
def hum(): t = T(2.6); u = t / t[-1]; e = np.sin(np.pi * u) ** .7; return sum(np.sin(pi2 * sweep(t, f, f * 1.9) + i) * g for i, (f, g) in enumerate(((55, 1), (82.7, .7), (110.6, .6), (220.9, .3), (331, .18)))) * e * (1 + .35 * np.sin(pi2 * sweep(t, 6, 22))) + band(noise(len(t)), 1800, 5000) * e * .12
def paper(): t = T(.7); g = np.convolve((rng.rand(len(t)) > .996) * rng.rand(len(t)), np.exp(-np.arange(900) / 160.), "same"); u = t / t[-1]; return (band(noise(len(t)), 1400, 9000) * (g * 1.6 + np.exp(-((u - .25) / .13) ** 2) * .9)) * np.minimum(1, (1 - u) * 4)
def voice_bell(): t = T(2.4); u = t / t[-1]; e = np.minimum(1, t / .12) * (1 - u) ** .8; return room(growl(t, 62, 44, 17, ((210, 1.2), (520, .8), (1100, .3)), .5) * e + modes(t, 98, [(1, .16, 1.2), (1.19, .12, .9), (2, .12, .6)]), .9, .3)
def voice_crab():
    t = T(1.9); u = t / t[-1]; e = np.minimum(1, t / .08) * (1 - u) ** .7; x = growl(t, 88, 58, 33, ((330, 1), (760, .8), (1900, .4)), .8) * e
    for i in range(14): v = T(.05); put(x, modes(v, 900 + rng.rand() * 900, [(1, 1, .008), (2.2, .6, .005)]), .1 + i * .11 + rng.rand() * .04, .35)
    return x
def voice_loom(): t = T(2.3); u = t / t[-1]; e = np.sin(np.pi * u ** .7); v = 1 + .012 * np.sin(pi2 * 5.3 * t); f = 392 * (1 + .18 * np.sin(np.pi * u)) * v; ph = np.cumsum(f) / SR; return room((sum(np.sin(pi2 * ph * k) / k ** 1.6 for k in (1, 2, 3, 4)) * .5 + np.sin(pi2 * ph * 1.06) * .3 + band(noise(len(t)), 900, 3600) * .28) * e, 1.2, .5)
def voice_ray(): t = T(3.0); u = t / t[-1]; f = 150 + 210 * np.sin(np.pi * u) ** 2 + 90 * u; ph = np.cumsum(f * (1 + .01 * np.sin(pi2 * 4 * t))) / SR; e = np.sin(np.pi * u) ** .6; return room((np.sin(pi2 * ph) + .45 * np.sin(pi2 * ph * 2 + 1) + .2 * np.sin(pi2 * ph * 3)) * e, 1.6, .7)
def voice_orrery(): t = T(2.2); u = t / t[-1]; e = np.minimum(1, t / .03) * (1 - u) ** .9; ph = sweep(t, 74, 46); return room((np.sin(pi2 * ph + 3.2 * np.sin(pi2 * ph * 1.41) * (1 - u)) + .6 * np.sin(pi2 * ph * 2 + 2 * np.sin(pi2 * ph * 3.7) * (1 - u))) * e + modes(t, 520, [(1, .3, .7), (1.5, .2, .5), (2.7, .15, .3)]), .8, .3)
def voice_paper(): t = T(1.5); u = t / t[-1]; f = 620 * (1 + .55 * np.exp(-((u - .3) / .16) ** 2)) * (1 + .03 * np.sin(pi2 * 27 * t)); ph = np.cumsum(f) / SR; e = np.minimum(1, t / .04) * (1 - u) ** 1.1; return room((2 * (ph % 1) - 1) * e * .4 + np.sin(pi2 * ph) * e * .7 + band(noise(len(t)), 1500, 6000) * e * .35, .9, .35)

SOUNDS = [toll, slam, step, fall, whoosh, flame, snap, loom, thread, chime, spark, hum, paper, voice_bell, voice_crab, voice_loom, voice_ray, voice_orrery, voice_paper]
FAR = {"toll", "slam", "fall", "voice_bell", "voice_crab", "voice_loom", "voice_ray", "voice_orrery", "voice_paper"}
if __name__ == "__main__":
    os.makedirs(f"{OUT}/sounds/boss", exist_ok=True); J = {}
    for f in SOUNDS:
        n = f.__name__; x = f(); x = band(x, 28, 15000); k = int(SR * .02); x[-k:] *= np.linspace(1, 0, k); x = np.tanh(x / np.quantile(np.abs(x), .992) * 1.1); x *= .72 / np.abs(x).max()  # vorbis overshoots, leave headroom
        assert np.isfinite(x).all() and abs(x.mean()) < .02 and np.sqrt((x ** 2).mean()) > .02, n
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "4", f"{OUT}/sounds/boss/{n}.ogg"], input=x.astype("<f4").tobytes(), check=True)
        J[n] = dict(subtitle=f"subtitles.hyrulecreatures.{n}", sounds=[dict(name=f"hyrulecreatures:boss/{n}", attenuation_distance=48 if n in FAR else 28)]); print(f"{n}: {len(x) / SR:.2f}s rms {np.sqrt((x ** 2).mean()):.2f}")
    json.dump(J, open(f"{OUT}/sounds.json", "w"), indent=1)
