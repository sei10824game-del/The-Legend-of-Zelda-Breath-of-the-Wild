package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.Species;
import com.hyrulecreatures.boss.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

/** Light drawn as geometry: shock rings, beams, ribbons, orbs, lightning. Everything is additive and unlit. */
public final class BossFx extends RenderType {
    private BossFx() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {}); }
    public static final RenderType GLOW = create("hc_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true,
        CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false));

    public static int color(Species s) { return switch (s) { case BELL_WARDEN -> 0x6FF0D0; case KILN_CRAB -> 0xFF7A26; case LOOM_SHADE -> 0xFFC85A; case LANTERN_RAY -> 0x86DCFF; case STORM_ORRERY -> 0x6E8CFF; default -> 0xFFE2B8; }; }
    /** bones that leave a trail during a move */
    static String[] trail(Move m) {
        return switch (m) {
            case SNAP -> new String[]{"clawR"}; case HAMMER -> new String[]{"clawR", "clawL"}; case LASH -> new String[]{"handR0", "handL0"}; case SHUTTLES -> new String[]{"shuttle0", "shuttle1", "shuttle2"};
            case FAN, BLADES, BLINK -> new String[]{"fan4"}; case CDIVE -> new String[]{"cwL2", "cwR2"}; case DIVE -> new String[]{"wingL4", "wingR4"}; case TAILWHIP -> new String[]{"tail6"}; case TOLL -> new String[]{"striker"};
            case IMPALE -> new String[]{"limb0b", "limb1b", "limb2b", "limb3b"}; default -> null;
        };
    }

    // ---------------------------------------------------------------- primitives
    static void v(VertexConsumer c, Matrix4f m, float x, float y, float z, int rgb, float a) { c.vertex(m, x, y, z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255)).endVertex(); }
    static void quad(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, Vector3f d, Vector3f e, int rgb, float a0, float a1) { v(c, m, a.x, a.y, a.z, rgb, a0); v(c, m, b.x, b.y, b.z, rgb, a0); v(c, m, d.x, d.y, d.z, rgb, a1); v(c, m, e.x, e.y, e.z, rgb, a1); }
    /** flat ring fading inwards, with an optional curtain of light standing on it */
    static void ring(VertexConsumer c, Matrix4f m, float y, float r, float w, float wall, int rgb, float a) {
        int n = 64; for (int i = 0; i < n; i++) {
            float p = Mth.TWO_PI * i / n, q = Mth.TWO_PI * (i + 1) / n, x0 = Mth.cos(p), z0 = Mth.sin(p), x1 = Mth.cos(q), z1 = Mth.sin(q), in = Math.max(0, r - w);
            v(c, m, x0 * in, y, z0 * in, rgb, 0); v(c, m, x1 * in, y, z1 * in, rgb, 0); v(c, m, x1 * r, y, z1 * r, rgb, a); v(c, m, x0 * r, y, z0 * r, rgb, a);
            if (wall > 0) { float h = wall * (0.75f + 0.25f * Mth.sin(p * 9 + r * 3)); v(c, m, x0 * r, y, z0 * r, rgb, a); v(c, m, x1 * r, y, z1 * r, rgb, a); v(c, m, x1 * (r + h * 0.25f), y + h, z1 * (r + h * 0.25f), rgb, 0); v(c, m, x0 * (r + h * 0.25f), y + h, z0 * (r + h * 0.25f), rgb, 0); }
        }
    }
    /** soft round glow facing the camera */
    static void orb(VertexConsumer c, Matrix4f m, Quaternionf cam, float x, float y, float z, float r, int rgb, float a) {
        Vector3f o = new Vector3f(x, y, z); int n = 16; for (int i = 0; i < n; i++) {
            float p = Mth.TWO_PI * i / n, q = Mth.TWO_PI * (i + 1) / n; Vector3f u = cam.transform(new Vector3f(Mth.cos(p) * r, Mth.sin(p) * r, 0)).add(o), w = cam.transform(new Vector3f(Mth.cos(q) * r, Mth.sin(q) * r, 0)).add(o); quad(c, m, o, o, w, u, rgb, a, 0);
        }
    }
    /** a bar of light from a to b: hot core and coloured mantle, two crossed planes each */
    static void beam(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w, int rgb, float al) {
        Vector3f d = new Vector3f(b).sub(a), s = Math.abs(d.x) + Math.abs(d.z) < 1e-3f ? new Vector3f(1, 0, 0) : new Vector3f(d).cross(0, 1, 0).normalize(), t = new Vector3f(d).cross(s).normalize();
        for (int k = 0; k < 2; k++) for (Vector3f q : new Vector3f[]{s, t}) { float r = k == 0 ? w : w * 0.32f; int col = k == 0 ? rgb : 0xFFFFFF; float al2 = k == 0 ? al * 0.75f : al;
            for (int sg = -1; sg <= 1; sg += 2) quad(c, m, new Vector3f(a), new Vector3f(b), new Vector3f(q).mul(sg * r).add(b), new Vector3f(q).mul(sg * r).add(a), col, al2, 0); }
    }
    static void bolt(VertexConsumer c, Matrix4f m, Vector3f a, Vector3f b, float w, int seed, float jag, int rgb, float al) {
        java.util.Random r = new java.util.Random(seed); Vector3f p = new Vector3f(a); int n = Math.max(3, (int) (a.distance(b) / 0.9f)); for (int i = 1; i <= n; i++) {
            Vector3f q = a.lerp(b, i / (float) n, new Vector3f()); if (i < n) q.add((r.nextFloat() - 0.5f) * jag, (r.nextFloat() - 0.5f) * jag * 0.5f, (r.nextFloat() - 0.5f) * jag); beam(c, m, p, q, w, rgb, al); p = q; }
    }
    /** repeatable noise 0..1 (java.util.Random gives nearly the same first number for neighbouring seeds) */
    static float hash(int i, int k) { double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453; return (float) (v - Math.floor(v)); }
    private static float bell(float t, float a, float b, float c, float d) { return t <= a || t >= d ? 0 : t < b ? (t - a) / (b - a) : t > c ? (d - t) / (d - c) : 1; }

    // ---------------------------------------------------------------- per boss; the pose is at the entity's feet, world axes
    static void draw(BossAnim an, float pt, PoseStack ps, MultiBufferSource buf, Quaternionf cam) {
        BossMob e = an.e; VertexConsumer c = buf.getBuffer(GLOW); Matrix4f m = ps.last().pose(); int col = color(e.species); float t = an.moveTime(pt), u = e.species.scale / 16;
        Vector3f o = new Vector3f((float) Mth.lerp(pt, e.xo, e.getX()), (float) Mth.lerp(pt, e.yo, e.getY()), (float) Mth.lerp(pt, e.zo, e.getZ()));
        int skip = (int) ((1 - pt) * 4);
        for (var rb : an.ribbons.values()) { // trails
            Vector3f[] prev = null; int i = -skip, n = rb.pts().size(); for (Vector3f[] q : rb.pts()) { if (i > 0 && prev != null) { float a0 = 0.62f * (1 - i / (float) n); Vector3f a = new Vector3f(prev[0]).sub(o), b = new Vector3f(prev[1]).sub(o), d = new Vector3f(q[1]).sub(o), f = new Vector3f(q[0]).sub(o); v(c, m, a.x, a.y, a.z, rb.color(), 0); v(c, m, b.x, b.y, b.z, rb.color(), a0); v(c, m, d.x, d.y, d.z, rb.color(), a0); v(c, m, f.x, f.y, f.z, rb.color(), 0); } if (i >= 0) prev = q; i++; }
        }
        if (e.deathTime > 0) { float f = bell(e.deathTime + pt, 50, 84, 88, 91); if (f > 0) { orb(c, m, cam, 0, 1.6f, 0, 5 * f, col, 0.5f * f); orb(c, m, cam, 0, 1.6f, 0, 2.2f * f, 0xFFFFFF, 0.7f * f); } return; }
        if (an.code() == BossMob.PHASE) { float f = bell(t, 10, 34, 38, 60); orb(c, m, cam, 0, 2.6f, 0, 5.5f * f, col, 0.45f * f); if (t > 34) ring(c, m, 0.12f, (t - 34) * 0.8f, 2.4f, 2.2f, col, 0.8f * bell(t, 33, 35, 36, 56)); }
        if (an.code() == BossMob.INTRO) { if (t > 42) ring(c, m, 0.1f, (t - 42) * 0.7f, 1.6f, 1f, col, 0.6f * bell(t, 41, 43, 44, 60)); }
        Move mv = an.code() < BossMob.FIRST ? null : e.move(); if (mv == null || e.isDown()) return;
        float fl = an.groundBelow(pt) + 0.08f; // floor relative to the entity
        switch (mv) {
            case TOLL -> { for (int h : mv.hits) shock(c, m, fl, t - h, col, 1); if (t > 18 && t < 70) orb(c, m, cam, 0, 30 * u, 0, 1.8f + Mth.sin(t * 0.6f) * 0.2f, col, 0.35f); }
            case STOMP -> { float f = bell(t, 17, 18, 18, 27); if (f > 0) { Vector3f q = side(e, 3, 1.2f); ps.pushPose(); ps.translate(q.x, 0, q.z); ring(c, ps.last().pose(), fl, 1 + (t - 17) * 0.4f, 1, 0.8f, 0xD8C8A0, 0.55f * f); ps.popPose(); } }
            case DROP -> { if (t > 12 && t < 33) { float f = Mth.clamp((t - 14) / 18, 0, 1); ring(c, m, fl, 5.6f, 0.5f, 0, 0xFF5030, 0.8f); ring(c, m, fl, 5.6f * f, 5.6f, 0, 0xFF5030, 0.3f); } shock(c, m, fl, t - 32, col, 1.3f); }
            case REAR, HAMMER -> { float s = t - mv.hits[0], f = bell(s, 0, 1, 2, 12); if (f > 0) { Vector3f q = side(e, 3.3f, 0); ps.pushPose(); ps.translate(q.x, 0, q.z); ring(c, ps.last().pose(), fl, 1.4f + s * 0.45f, 1.8f, 1.4f, mv == Move.REAR ? 0xD8C8A0 : col, 0.7f * f); ps.popPose(); } }
            case FLAME -> { float f = bell(t, 12, 25, 64, 72); Vector3f q = an.at(an.rig.bone("head"), 0, pt).sub(o); orb(c, m, cam, q.x, q.y, q.z, (t < 26 ? 1.3f : 2f) * f + Mth.sin(t * 2.3f) * 0.12f, col, 0.75f * f);
                if (t > 25 && f > 0) { double y = Math.toRadians(e.getYRot() + 34 * Math.cos(Math.PI * (t - 26) / 20)); for (int i = 0; i < 40; i++) { float w = (i * 0.618f + t * 0.10f) % 1, d = 0.6f + w * 8; double a = y + (hash(i, 1) - 0.5f) * 0.46 * w; orb(c, m, cam, q.x - (float) Math.sin(a) * d, Math.max(0.5f, q.y - w * 1.1f) + (hash(i, 2) - 0.3f) * w * 1.4f, q.z + (float) Math.cos(a) * d, (0.4f + 1.0f * w) * f, w < 0.2f ? 0xFFD070 : w < 0.55f ? 0xFF8A20 : 0xD83814, 0.34f * (1 - w * w)); } } }
            case BLOOM, VOLLEY, GLARE -> {
                Vector3f q = an.at(an.rig.bone("lamp"), 0.55f, pt).sub(o); float f = mv == Move.GLARE ? bell(t, 6, 29, 34, 50) : bell(t, 4, mv.hits[0], mv.hits[mv.hits.length - 1], mv.total - 8); orb(c, m, cam, q.x, q.y, q.z, 2.2f * f, col, 0.6f * f);
                if (mv == Move.GLARE) { float s = t - 30; if (s < 0) ring3(c, m, cam, q, 5 * (1 - t / 30), 0xFFF2C0, 0.5f * t / 30); else { float g = Math.max(0, 1 - s / 14); orb(c, m, cam, q.x, q.y, q.z, 3 + s * 1.6f, 0xFFF6D8, 0.9f * g); for (int i = 0; i < 14; i++) { Vector3f d = cam.transform(new Vector3f(Mth.cos(i * 0.449f + 0.2f), Mth.sin(i * 0.449f + 0.2f), 0)).mul(4 + s * 1.4f + (i % 3)).add(q); beam(c, m, q, d, 0.4f, 0xFFF0C0, 0.7f * g); } } }
            }
            case BOLTS, STRIKE -> { float f = bell(t, 4, mv.hits[0], mv.hits[mv.hits.length - 1] + 2, mv.hits[mv.hits.length - 1] + 12); Vector3f q = an.at(an.rig.bone(mv == Move.BOLTS ? "eye" : "sun"), 0, pt).sub(o); orb(c, m, cam, q.x, q.y, q.z, 2.2f * f, col, 0.7f * f); arcs(c, m, e, q, t, f); if (mv == Move.STRIKE && t > 29 && t < 37) bolt(c, m, q, new Vector3f(q).add(0, 26, 0), 0.5f, (int) t, 2.4f, col, 1 - (t - 29) / 8); }
            case SAW -> { float f = bell(t, 10, 18, 52, 60); ring(c, m, 1.5f * e.species.scale * 0.66f, 3.5f, 0.9f, 0, col, 0.8f * f); ring(c, m, 1.5f * e.species.scale * 0.66f, 3.8f, 0.3f, 0, 0xFFFFFF, 0.8f * f); arcs(c, m, e, new Vector3f(0, 24 * u, 0), t, f); }
            case BEAMS -> {
                int n = e.phaseNow() > 0 ? 4 : 2; float w = t < 28 ? 0.06f : 0.62f * bell(t, 27, 30, 102, 107) * (1 + 0.12f * Mth.sin(t * 1.9f)), a = t < 28 ? 0.7f * t / 28 : 0.95f; Vector3f from = new Vector3f(0, (float) BossMob.BEAM_Y, 0);
                if (w > 0) for (int i = 0; i < n; i++) { double g = e.beamAngle(Math.max(28, t)) + i * Math.PI * 2 / n; Vector3f d = new Vector3f((float) -Math.sin(g), 0, (float) Math.cos(g)).mul((float) BossMob.BEAM_LEN).add(from); beam(c, m, from, d, w, col, a); if (t >= 28) { orb(c, m, cam, d.x, d.y, d.z, 1.3f, col, 0.7f); bolt(c, m, from, d, 0.08f, (int) (t / 2) + i * 31, 0.9f, 0xFFFFFF, 0.7f); } }
                beam(c, m, from, new Vector3f(0, 24 * u, 0), w * 0.8f, col, a); orb(c, m, cam, 0, 24 * u, 0, 2.6f, col, 0.6f * bell(t, 10, 28, 104, 116));
            }
            case NOVA -> { Vector3f q = new Vector3f(0, 24 * u, 0); if (t < 44) { float f = t / 44; ring(c, m, fl, 7, 0.5f, 0, 0xFF5060, 0.8f * f); ring(c, m, fl, 7 * f, 7, 0, 0xFF5060, 0.28f); ring3(c, m, cam, q, 8 * (1 - (t % 11) / 11), col, 0.5f * f); orb(c, m, cam, 0, q.y, 0, 1 + 2 * f, 0xFFFFFF, 0.6f * f); arcs(c, m, e, q, t, f); } else { float s = t - 44, g = Math.max(0, 1 - s / 16); orb(c, m, cam, 0, q.y, 0, 3 + s * 0.9f, col, 0.9f * g); orb(c, m, cam, 0, q.y, 0, 2 + s * 0.4f, 0xFFFFFF, g); shock(c, m, fl, s, col, 1.5f); } }
            default -> {}
        }
    }
    private static void shock(VertexConsumer c, Matrix4f m, float y, float s, int col, float h) { float r = s * (float) BossMob.RING_SPEED; if (s <= 0 || r > BossMob.RING_MAX) return; float a = (1 - r / (float) BossMob.RING_MAX) * 0.95f + 0.05f; ring(c, m, y, r, 1.1f, h * 0.9f, col, a); ring(c, m, y + 0.02f, r + 0.12f, 0.25f, 0, 0xFFFFFF, a); }
    private static void ring3(VertexConsumer c, Matrix4f m, Quaternionf cam, Vector3f o, float r, int rgb, float a) {
        if (r <= 0) return; for (int i = 0; i < 40; i++) { float p = Mth.TWO_PI * i / 40, q = Mth.TWO_PI * (i + 1) / 40; Vector3f x = cam.transform(new Vector3f(Mth.cos(p), Mth.sin(p), 0)), y = cam.transform(new Vector3f(Mth.cos(q), Mth.sin(q), 0));
            quad(c, m, new Vector3f(x).mul(r * 0.8f).add(o), new Vector3f(y).mul(r * 0.8f).add(o), new Vector3f(y).mul(r).add(o), new Vector3f(x).mul(r).add(o), rgb, 0, a); }
    }
    private static void arcs(VertexConsumer c, Matrix4f m, BossMob e, Vector3f from, float t, float f) {
        if (f <= 0) return; for (int i = 0; i < 3; i++) { java.util.Random r = new java.util.Random((int) (t / 2) * 97L + i * 13L + e.getId()); double a = r.nextDouble() * 6.283, h = r.nextDouble() * 2 - 1; float d = 2 + r.nextFloat() * 1.6f; bolt(c, m, from, new Vector3f((float) Math.cos(a) * d, (float) h * 1.8f, (float) Math.sin(a) * d).add(from), 0.07f, r.nextInt(), 0.7f, 0xDDE4FF, 0.9f * f); }
    }
    private static Vector3f side(BossMob e, float d, float s) { double a = Math.toRadians(e.getYRot()); return new Vector3f((float) (-Math.sin(a) * d - Math.cos(a) * s), 0, (float) (Math.cos(a) * d - Math.sin(a) * s)); }
}
