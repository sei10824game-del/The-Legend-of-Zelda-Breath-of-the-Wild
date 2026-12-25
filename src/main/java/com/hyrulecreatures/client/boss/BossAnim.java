package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.HyruleMob;
import com.hyrulecreatures.Species;
import com.hyrulecreatures.boss.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.*;
import org.joml.Math;

/** Everything that moves on one boss: clips with cross-fades, feet planted in the world (two-bone IK), and springs for whatever dangles. Steps at 20 Hz, drawn in between. */
public final class BossAnim {
    private static final class Foot { Vector3f at = new Vector3f(), old = new Vector3f(), from = new Vector3f(), to = new Vector3f(); float s = -1, n = 5; }
    public record Ribbon(int color, ArrayDeque<Vector3f[]> pts) {}

    public final Rig rig; public final BossMob e; public final Matrix4f[] m; private final float k; // blocks per unit
    private final float[] r, p, s, r0, p0, s0; // current sample, and the pose we are fading from
    private int last = -1, seq = -1, start; private String clip = "", idle = "idle"; private float fadeAt = -99, idleT, idleO;
    private final Vector3f[] off, offO, vel, tipW, tipV; private final Foot[] feet; private final Integer[] legOf; private final int hull; private boolean planted; private int air;
    private final Vector3f lean = new Vector3f(), leanO = new Vector3f(), leanV = new Vector3f(); private float bob, bobO, slopeX, slopeXO, slopeZ, slopeZO, yawO;
    public final Map<Integer, Ribbon> ribbons = new HashMap<>();

    BossAnim(Rig rig, BossMob e) {
        this.rig = rig; this.e = e; k = e.species.scale / 16f; int n = rig.names.length;
        m = new Matrix4f[n]; off = new Vector3f[n]; offO = new Vector3f[n]; vel = new Vector3f[n]; tipW = new Vector3f[n]; tipV = new Vector3f[n];
        for (int i = 0; i < n; i++) { m[i] = new Matrix4f(); off[i] = new Vector3f(); offO[i] = new Vector3f(); vel[i] = new Vector3f(); tipV[i] = new Vector3f(); }
        hull = rig.bone("hull"); r = new float[n * 3]; p = new float[n * 3]; s = new float[n * 3]; r0 = new float[n * 3]; p0 = new float[n * 3]; s0 = new float[n * 3];
        feet = new Foot[rig.legs.size()]; legOf = new Integer[n]; for (int i = 0; i < feet.length; i++) { feet[i] = new Foot(); legOf[rig.legs.get(i).thigh()] = i; }
    }

    // ---------------------------------------------------------------- clock and clip choice
    public float moveTime(float pt) { return last - start + pt; }
    public int code() { return seq & 255; }
    private String wanted() {
        if (e.deathTime > 0 || e.isDeadOrDying()) return "death";
        if (e.isDown()) return "down";
        Move mv = e.move(); int c = e.code();
        return mv != null ? mv.clip() : c == BossMob.INTRO ? "intro" : c == BossMob.PHASE ? "phase" : "";
    }
    private float clipTime(float pt) { return clip.equals("death") ? e.deathTime + pt : clip.equals("down") ? HyruleMob.DOWN_TIME - e.downLeft() + pt : moveTime(pt); }

    /** catches up with the entity's clock; returns true when a new tick was simulated */
    boolean step() {
        if (last == e.tickCount) return false;
        if (last < 0 || e.tickCount - last > 5) { yawO = e.yBodyRot; for (Vector3f v : off) v.zero(); planted = false; }
        boolean first = last < 0; if (!first) sample(0);
        last = e.tickCount;
        if (first) { seq = e.seq(); start = last < 5 ? last : last - 1000; } // came into view in the middle of something: treat it as over
        if (e.seq() != seq) { seq = e.seq(); start = last; ribbons.clear(); }
        String want = wanted(), id = e.phaseNow() > 0 ? "idle2" : "idle";
        if (!want.equals(clip) || !id.equals(idle)) {
            if (!first) { System.arraycopy(r, 0, r0, 0, r.length); System.arraycopy(p, 0, p0, 0, p.length); System.arraycopy(s, 0, s0, 0, s.length); fadeAt = last; }
            clip = want; if (!id.equals(idle)) { idle = id; idleT = 0; }
        }
        idleO = idleT; if (!clip.equals("death")) idleT += clip.equals("down") ? 0.25f : 1;
        body(); if (feet.length > 0) feet(); springs(); trails();
        return true;
    }

    private boolean crane() { return e.phaseNow() > 0 && !(code() == BossMob.PHASE && moveTime(0) < 24); }

    private void sample(float pt) {
        Rig.Clip base = rig.clips.get(idle), top = rig.clips.get(clip); float bt = Mth.lerp(pt, idleO, idleT) % base.len(), tt = top == null ? 0 : clipTime(pt);
        float w = Mth.clamp((last + pt - fadeAt) / 5f, 0, 1); w = w * w * (3 - 2 * w);
        for (int i = 0; i < rig.names.length; i++) for (int a = 0; a < 3; a++) {
            int q = i * 3 + a; r[q] = pick(base.r()[i], top == null ? null : top.r()[i], bt, tt, a, 0); p[q] = pick(base.p()[i], top == null ? null : top.p()[i], bt, tt, a, 0); s[q] = pick(base.s()[i], top == null ? null : top.s()[i], bt, tt, a, 1);
            if (w < 1) { float d = r[q] - r0[q]; d -= Mth.TWO_PI * Math.round(d / Mth.TWO_PI); r[q] -= d * (1 - w); p[q] = Mth.lerp(w, p0[q], p[q]); s[q] = Mth.lerp(w, s0[q], s[q]); }
        }
        if (e.species == Species.PAPER_REGENT) { int hide = rig.bone(crane() ? "court" : "crane"), show = rig.bone(crane() ? "crane" : "court"); for (int a = 0; a < 3; a++) { s[hide * 3 + a] = 0; if (s[show * 3 + a] < 0.01f) s[show * 3 + a] = 1; } }
    }
    private static float pick(float[][] base, float[][] top, float bt, float tt, int a, float def) { return top != null ? Rig.ev(top, tt, a + 1) : base != null ? Rig.ev(base, bt, a + 1) : def; }

    // ---------------------------------------------------------------- pose
    /** bone matrices at partial tick pt; loose = with springs */
    void pose(float pt, boolean loose) {
        sample(pt); Vector3f v = new Vector3f(); Quaternionf q = new Quaternionf(); boolean[] done = new boolean[m.length];
        for (int i = 0; i < m.length; i++) {
            if (done[i]) continue; // shin or foot, already placed with its thigh
            if (legOf[i] != null) { Rig.Leg l = rig.legs.get(legOf[i]); ik(l, feet[legOf[i]], pt); done[l.shin()] = true; if (l.foot() >= 0) done[l.foot()] = true; continue; }
            Matrix4f t = m[i]; if (rig.parent[i] < 0) t.identity(); else t.set(m[rig.parent[i]]);
            t.translate(rig.rest[i].x + p[i * 3], rig.rest[i].y + p[i * 3 + 1], rig.rest[i].z + p[i * 3 + 2]);
            if (i == hull) {
                t.translate(0, Mth.lerp(pt, bobO, bob), 0); lean.lerp(leanO, 1 - pt, v); t.rotateX(v.x + Mth.lerp(pt, slopeXO, slopeX)); t.rotateZ(v.z + Mth.lerp(pt, slopeZO, slopeZ));
            }
            if (loose) { offO[i].lerp(off[i], pt, v); float a = v.length(); if (a > 1e-4f) t.rotate(q.setAngleAxis(a, v.x / a, v.y / a, v.z / a)); }
            t.rotateZYX(r[i * 3 + 2], r[i * 3 + 1], r[i * 3]).scale(s[i * 3], s[i * 3 + 1], s[i * 3 + 2]);
        }
    }

    // world <-> model, for the body position and heading at partial tick pt
    Vector3f world(Vector3f u, float pt) {
        float a = (180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD; Vector3f v = new Vector3f(-u.x * k, 1.5f * 16 * k - u.y * k, u.z * k).rotateY(a);
        return v.add((float) Mth.lerp(pt, e.xo, e.getX()), (float) Mth.lerp(pt, e.yo, e.getY()), (float) Mth.lerp(pt, e.zo, e.getZ()));
    }
    private Vector3f model(Vector3f w, float pt) {
        float a = (180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD;
        Vector3f v = new Vector3f(w).sub((float) Mth.lerp(pt, e.xo, e.getX()), (float) Mth.lerp(pt, e.yo, e.getY()), (float) Mth.lerp(pt, e.zo, e.getZ())).rotateY(-a); return new Vector3f(-v.x / k, 24 - v.y / k, v.z / k);
    }
    private Vector3f modelDir(Vector3f w) { Vector3f v = new Vector3f(w).rotateY(-(180 - e.yBodyRot) * Mth.DEG_TO_RAD); return new Vector3f(-v.x, -v.y, v.z); }
    /** where a point of a bone is in the world */
    public Vector3f at(int bone, float f, float pt) { return world(m[bone].transformPosition(new Vector3f(rig.tip[bone]).mul(f)), pt); }

    private void ik(Rig.Leg l, Foot f, float pt) {
        Matrix4f hull = m[rig.parent[l.thigh()]]; Quaternionf qh = hull.getNormalizedRotation(new Quaternionf()); int tr = l.track() * 3;
        Vector3f hip = hull.transformPosition(new Vector3f(rig.rest[l.thigh()])), end = model(f.old.lerp(f.at, pt, new Vector3f()), pt).add(p[tr], p[tr + 1], p[tr + 2]).sub(l.sole());
        float a = l.thighDir().length(), b = l.shinDir().length(); Vector3f d = new Vector3f(end).sub(hip); float n = d.length(); d.div(Math.max(n, 1e-3f));
        n = Mth.clamp(n, Math.abs(a - b) + 0.05f, a + b - 0.02f); end.set(d).mul(n).add(hip);
        Vector3f pole = qh.transform(new Vector3f(l.pole())); pole.sub(new Vector3f(d).mul(pole.dot(d))); if (pole.lengthSquared() < 1e-5f) pole.set(0, 0, -1); pole.normalize();
        float x = (a * a - b * b + n * n) / (2 * n), h = Mth.sqrt(Math.max(0, a * a - x * x)); Vector3f knee = new Vector3f(d).mul(x).add(pole.mul(h)).add(hip);
        Quaternionf q1 = new Quaternionf().rotationTo(qh.transform(new Vector3f(l.thighDir())), new Vector3f(knee).sub(hip)).mul(qh), q2 = new Quaternionf().rotationTo(q1.transform(new Vector3f(l.shinDir())), new Vector3f(end).sub(knee)).mul(q1);
        m[l.thigh()].translationRotate(hip.x, hip.y, hip.z, q1); m[l.shin()].translationRotate(knee.x, knee.y, knee.z, q2);
        if (l.foot() >= 0) m[l.foot()].translationRotate(end.x, end.y, end.z, new Quaternionf().slerp(qh, 0.25f));
    }

    // ---------------------------------------------------------------- simulation, once per tick
    private void body() {
        Vector3f v = modelDir(new Vector3f((float) (e.getX() - e.xo), 0, (float) (e.getZ() - e.zo))); if (v.lengthSquared() > 4) v.zero(); float turn = Mth.clamp(Mth.wrapDegrees(e.yBodyRot - yawO), -30, 30); yawO = e.yBodyRot;
        boolean legs = feet.length > 0; float g = legs ? 0.25f : e.flying() ? 1.1f : 0.8f; leanO.set(lean); boolean stiff = e.isDown() || e.deathTime > 0;
        leanV.add((stiff ? 0 : Mth.clamp(-v.z * g, -0.3f, 0.45f) - lean.x) * 0.10f, 0, (stiff ? 0 : Mth.clamp(-turn * (legs ? 0.006f : 0.03f) + v.x * g * 0.5f, -0.4f, 0.4f) - lean.z) * 0.10f).mul(0.72f); lean.add(leanV);
    }

    private float floor(float x, float y, float z) { return floor(x, y, z, 6); }
    private float floor(float x, float y, float z, int deep) {
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y + 1.6f), Mth.floor(z));
        for (int i = 0; i < deep; i++) { var sh = e.level().getBlockState(b).getCollisionShape(e.level(), b); if (!sh.isEmpty()) return (float) (b.getY() + sh.max(Direction.Axis.Y)); b.move(0, -1, 0); }
        return y;
    }
    /** height of the ground under the body relative to its feet (0 when standing) */
    float groundBelow(float pt) { float y = (float) Mth.lerp(pt, e.yo, e.getY()); return e.onGround() ? 0 : floor((float) e.getX(), y, (float) e.getZ(), 16) - y; }
    private void feet() {
        Vector3f v = new Vector3f((float) (e.getX() - e.xo), 0, (float) (e.getZ() - e.zo)); float sp = v.length(); if (sp > 2) { planted = false; v.zero(); sp = 0; }
        air = e.onGround() ? 0 : air + 1; boolean fly = air > 2 || !planted; int busy = -1; float legLen = (rig.legs.get(0).thighDir().length() + rig.legs.get(0).shinDir().length()) * k;
        for (int i = 0; i < feet.length; i++) if (feet[i].s >= 0) busy = rig.legs.get(i).group();
        float up = 0, roll = 0, sx = 0, sz = 0, sxx = 0.01f, szz = 0.01f, mean = 0;
        for (int i = 0; i < feet.length; i++) {
            Foot f = feet[i]; Rig.Leg l = rig.legs.get(i); f.old.set(f.at); Vector3f home = world(l.tip(), 1);
            if (fly) { f.at.set(home); if (!planted) f.old.set(home); f.s = -1; }
            else {
                if (air == 0) home.y = floor(home.x, (float) e.getY(), home.z);
                float d = Math.sqrt(Mth.square(home.x - f.at.x) + Mth.square(home.z - f.at.z)), stride = legLen * 0.34f + sp * 1.5f;
                if (f.s < 0 && (d > stride && (busy < 0 || busy == l.group()) || d > stride * 2.6f || busy < 0 && sp < 0.01f && d > legLen * 0.12f && (e.tickCount + i * 7) % 24 == 0) && !e.isDown() && e.deathTime == 0) { f.from.set(f.at); f.s = 0; f.n = Mth.clamp(8 - sp * 14, 3, 8); busy = l.group(); }
                if (f.s >= 0) {
                    f.s = Math.min(1, f.s + 1 / f.n); float left = (1 - f.s) * f.n + f.n * 0.6f; f.to.set(home).add(v.x * left, 0, v.z * left); f.to.y = floor(f.to.x, (float) e.getY(), f.to.z);
                    float u = f.s * f.s * (3 - 2 * f.s); f.from.lerp(f.to, u, f.at); f.at.y += Mth.sin(f.s * Mth.PI) * legLen * 0.24f; up += Mth.sin(f.s * Mth.PI); roll += Math.signum(l.tip().x) * Mth.sin(f.s * Mth.PI);
                    if (f.s >= 1) { f.s = -1; land(f.at, 0.6f); }
                } else if (Math.abs(f.at.y - home.y) > 0.02f && d < 1) f.at.y = Mth.lerp(0.4f, f.at.y, floor(f.at.x, (float) e.getY(), f.at.z)); // the block below changed
            }
            float h = (f.s >= 0 ? f.to.y : f.at.y) - (float) e.getY(), x = l.tip().x * k, z = l.tip().z * k; mean += h / feet.length; sx += h * x; sxx += x * x; sz += h * z; szz += z * z;
        }
        if (fly && air <= 2) planted = true; if (air > 2) { mean = sx = sz = 0; }
        bobO = bob; bob = Mth.lerp(0.35f, bob, -Mth.clamp(mean, -1, 1) / k * 0.6f - up * 0.5f); slopeXO = slopeX; slopeZO = slopeZ;
        slopeX = Mth.lerp(0.2f, slopeX, (float) java.lang.Math.atan(sz / szz) * 0.7f); slopeZ = Mth.lerp(0.2f, slopeZ, (float) -java.lang.Math.atan(sx / sxx) * 0.7f + roll * 0.012f);
    }
    void land(Vector3f at, float power) {
        boolean big = e.species == Species.BELL_WARDEN; var lv = e.level(); var st = lv.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z)); if (e.isInvisible()) return;
        if (!st.isAir()) for (int i = 0; i < (big ? 9 : 4); i++) { double a = e.getRandom().nextDouble() * 6.283, c = Math.cos(a), z = Math.sin(a); lv.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st), at.x + c * 0.5, at.y + 0.1, at.z + z * 0.5, c * 0.12, 0.12, z * 0.12); }
        if (big) for (int i = 0; i < 3; i++) lv.addParticle(ParticleTypes.POOF, at.x, at.y + 0.15, at.z, e.getRandom().nextGaussian() * 0.05, 0.02, e.getRandom().nextGaussian() * 0.05);
        lv.playLocalSound(at.x, at.y, at.z, BossSounds.STEP.get(), net.minecraft.sounds.SoundSource.HOSTILE, big ? 1.4f : 0.5f, (big ? 0.8f : 1.5f) + e.getRandom().nextFloat() * 0.15f, false);
        if (big) BossClient.shake(new Vec3(at.x, at.y, at.z), 0.14f * power, 14);
    }

    private void springs() {
        pose(0, false); Vector3f v = new Vector3f(), a = new Vector3f(), f = new Vector3f(), dir = new Vector3f(), up = new Vector3f(); Quaternionf q = new Quaternionf();
        for (Rig.Chain c : rig.chains) {
            float gain = 1 / (1 + 0.35f * (c.bones().length - 1));
            for (int j = 0; j < c.bones().length; j++) {
                int i = c.bones()[j]; Vector3f w = at(i, 1, 0); boolean fresh = tipW[i] == null; if (fresh) tipW[i] = new Vector3f(w);
                w.sub(tipW[i], v); if (v.lengthSquared() > 6) v.zero(); v.sub(tipV[i], a); if (fresh) a.zero(); tipV[i].set(v); tipW[i].set(w);
                f.set(v).mul(-1.6f * c.drag()).fma(-2.2f, a); f = modelDir(f); if (rig.parent[i] >= 0) m[rig.parent[i]].getNormalizedRotation(q).conjugate(); else q.identity(); q.transform(f);
                dir.set(rig.tip[i]).normalize(); float hang = Math.max(0, dir.y); q.transform(up.set(0, 1, 0)); f.fma(0.15f + 0.85f * hang * hang, up.sub(0, 1, 0));
                dir.cross(f, v).mul(gain); float n = v.length(); if (n > 1.1f) v.mul(1.1f / n);
                v.x += c.sway() * 0.05f * Mth.sin(last * 0.071f + i * 1.7f) * gain; v.z += c.sway() * 0.05f * Mth.sin(last * 0.053f + i * 2.3f) * gain;
                offO[i].set(off[i]); vel[i].add(v.sub(off[i]).mul(c.stiff() * 1.6f)).mul(c.damp()); off[i].add(vel[i]);
            }
        }
    }

    /** weapon and wing-tip trails: four samples of the coming tick, so a fast swing still draws a smooth arc (the renderer skips those still ahead) */
    private void trails() {
        for (Ribbon t : ribbons.values()) for (int i = 0; i < 2 && !t.pts.isEmpty(); i++) t.pts.removeLast();
        ribbons.values().removeIf(t -> t.pts.isEmpty());
        Move mv = clip.isEmpty() || clip.equals("down") || clip.equals("death") ? null : e.move(); String[] on = mv == null ? null : BossFx.trail(mv); if (on == null) return;
        float t = moveTime(0); if (t < mv.hits[0] - 4 || t > mv.hits[mv.hits.length - 1] + (mv == Move.DIVE || mv == Move.CDIVE ? 26 : mv == Move.SHUTTLES ? 48 : 3)) return;
        for (int j = 1; j <= 4; j++) {
            pose(j / 4f, true);
            for (String n : on) { int b = rig.bone(n); if (b >= 0) { var rb = ribbons.computeIfAbsent(b, x -> new Ribbon(BossFx.color(e.species), new ArrayDeque<>())); rb.pts.addFirst(new Vector3f[]{at(b, 0.25f, j / 4f), at(b, 1, j / 4f)}); while (rb.pts.size() > 26) rb.pts.removeLast(); } }
        }
    }
}
