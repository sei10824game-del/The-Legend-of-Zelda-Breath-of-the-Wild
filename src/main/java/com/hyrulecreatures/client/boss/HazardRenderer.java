package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.HyruleCreatures;
import com.hyrulecreatures.boss.Hazard;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.*;
import org.joml.Math;

public final class HazardRenderer extends EntityRenderer<Hazard> {
    static final ResourceLocation TEX = new ResourceLocation(HyruleCreatures.ID, "textures/entity/boss/props.png"), GLOW = new ResourceLocation(HyruleCreatures.ID, "textures/entity/boss/props_glow.png");
    private static Rig props; private static Matrix4f[] rest;
    public HazardRenderer(EntityRendererProvider.Context c) { super(c); props = null; } // reloaded together with the other renderers
    @Override public ResourceLocation getTextureLocation(Hazard h) { return TEX; }

    /** one prop of the shared mesh, standing on the pose's origin (y up, blocks) */
    static void prop(String name, PoseStack ps, MultiBufferSource buf, int light, float scale) {
        if (props == null) { props = new Rig("props"); rest = new Matrix4f[props.names.length]; for (int i = 0; i < rest.length; i++) rest[i] = new Matrix4f(); }
        ps.pushPose(); ps.scale(-scale / 16, -scale / 16, scale / 16); int b = props.bone(name);
        props.draw(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), rest, b, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1); props.draw(ps, buf.getBuffer(RenderType.eyes(GLOW)), rest, b, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.9f, 0.9f, 0.9f, 1); ps.popPose();
    }

    private static int color(int t) { return switch (t) { case Hazard.POT, Hazard.EMBER -> 0xFF6A20; case Hazard.BOLT -> 0x8EA6FF; case Hazard.SNARE -> 0xFFC85A; case Hazard.BLOOM -> 0x86DCFF; case Hazard.SHOCK -> 0x6FF0D0; case Hazard.FEATHER -> 0xFF6A80; case Hazard.NEEDLE -> 0xFFB040; default -> 0xE0C890; }; }

    @Override public void render(Hazard h, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        int ty = h.type(), d = h.delay(), col = color(ty), seed = h.getId() * 7919; float t = h.tickCount + pt, r = h.radius(), s = t - d, spin = (seed & 255) * 1.4f; Quaternionf cam = entityRenderDispatcher.cameraOrientation();
        VertexConsumer c = buf.getBuffer(BossFx.GLOW); Matrix4f m = ps.last().pose();
        if (s < 0 && ty != Hazard.EMBER) { float f = t / d; BossFx.ring(c, m, 0.06f, r, 0.35f, 0, col, 0.9f); BossFx.ring(c, m, 0.07f, r * f, r, 0, col, 0.22f + 0.2f * f); BossFx.ring(c, m, 0.08f, r * f, 0.2f, 0, 0xFFFFFF, 0.5f * f); }
        else if (s < 8) BossFx.ring(c, m, 0.07f, r * (0.8f + s * 0.08f), r * 0.7f, 0.9f, col, 0.8f * (1 - s / 8));
        float grow = s < 0 ? 0 : s < 2.5f ? 1.15f * s / 2.5f : s < 4 ? 1.15f - 0.1f * (s - 2.5f) : Mth.clamp((h.linger() - s) / 5, 0, 1); // springs out of the ground, sinks back
        switch (ty) {
            case Hazard.POT -> { if (s < 0 && s > -16) { float q = -s / 16; ps.pushPose(); ps.translate(0, 15 * q, 0); ps.translate(0, 0.8, 0); ps.mulPose(Axis.XP.rotationDegrees(t * 14 + spin)); ps.mulPose(Axis.ZP.rotationDegrees(t * 9)); prop("pot", ps, buf, light, 1.5f); ps.popPose(); c = buf.getBuffer(BossFx.GLOW); BossFx.beam(c, m, new Vector3f(0, 15 * q + 0.8f, 0), new Vector3f(0, 15 * q + 5, 0), 0.4f, col, 0.5f); } }
            case Hazard.BOLT -> { if (s >= 0 && s < 9) { float a = 1 - s / 9; for (int i = 0; i < 2; i++) BossFx.bolt(c, m, new Vector3f(0, 28, 0), new Vector3f(0, 0, 0), 0.42f - i * 0.2f, seed + (int) (s / 2) * 31 + i, 2.2f, col, a); BossFx.orb(c, m, cam, 0, 0.6f, 0, 2.6f, col, 0.8f * a); } else if (s < 0) for (int i = 0; i < 2; i++) { java.util.Random q = new java.util.Random(seed + (int) (t / 3) * 17L + i); double a = q.nextDouble() * 6.283; BossFx.bolt(c, m, new Vector3f(0, 0.05f, 0), new Vector3f((float) Math.cos(a) * r, 0.1f, (float) Math.sin(a) * r), 0.05f, q.nextInt(), 0.5f, col, 0.7f * t / d); } }
            case Hazard.SNARE -> { float a = s < 0 ? 0.35f * t / d : Mth.clamp((h.linger() - s) / 6, 0, 1), up = s < 0 ? 0.05f : 1.1f * Mth.clamp(s / 2, 0, 1); Vector3f[] p = new Vector3f[9]; for (int i = 0; i < 9; i++) { double w = i * Math.PI / 4 + spin; p[i] = new Vector3f((float) Math.cos(w) * r, 0.06f, (float) Math.sin(w) * r); } Vector3f top = new Vector3f(0, up, 0); for (int i = 0; i < 8; i++) { BossFx.beam(c, m, top, p[i], 0.05f, col, a); for (int k = 1; k < 4; k++) BossFx.beam(c, m, top.lerp(p[i], k / 3.4f, new Vector3f()), top.lerp(p[i + 1], k / 3.4f, new Vector3f()), 0.04f, col, a); } }
            case Hazard.BLOOM, Hazard.SPIKE, Hazard.NEEDLE -> { if (grow > 0.01f) { ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(spin)); if (ty == Hazard.SPIKE) ps.mulPose(Axis.XP.rotationDegrees(10)); ps.scale(1, grow, 1); prop(ty == Hazard.BLOOM ? "bloom" : ty == Hazard.SPIKE ? "spike" : "needle", ps, buf, light, ty == Hazard.NEEDLE ? 1.6f : r * 0.62f); ps.popPose(); } }
            case Hazard.FEATHER -> { if (s > -9) { float q = Math.max(0, -s / 9); ps.pushPose(); ps.translate(0, 11 * q, 0); ps.mulPose(Axis.YP.rotationDegrees(spin)); ps.mulPose(Axis.XP.rotationDegrees(12)); prop("feather", ps, buf, light, 1.3f * (s < 6 ? 1 : Mth.clamp((h.linger() - s) / 6, 0, 1))); ps.popPose(); if (q > 0) { c = buf.getBuffer(BossFx.GLOW); BossFx.beam(c, m, new Vector3f(0, 11 * q + 1, 0), new Vector3f(0, 11 * q + 4, 0), 0.12f, 0xFFF0E0, 0.6f); } } }
            case Hazard.SHOCK -> { if (s >= 0 && s < 12) BossFx.ring(c, m, 0.1f, 0.5f + r * s / 9, 1.4f, 1.6f * (1 - s / 12), col, 1 - s / 12); }
            case Hazard.EMBER -> { float a = Mth.clamp(s / 6, 0, 1) * Mth.clamp((h.linger() - s) / 14, 0, 1) * (0.7f + 0.15f * Mth.sin(t * 0.7f + seed)); BossFx.ring(c, m, 0.05f, r, r, 0, col, 0.55f * a); BossFx.orb(c, m, new Quaternionf().rotateX(-Mth.HALF_PI), 0, 0.06f, 0, r, 0xFFC040, 0.8f * a); }
            default -> {}
        }
    }
}
