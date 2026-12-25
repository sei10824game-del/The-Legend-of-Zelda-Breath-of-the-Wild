package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.Shot;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import java.lang.Math;
import org.joml.*;

/** Bolts, needles and paper blades with a glow and a streak of light behind them; thrown things keep their item look but tumble. */
public final class ShotRenderer extends EntityRenderer<Shot> {
    private final ItemRenderer items;
    public ShotRenderer(EntityRendererProvider.Context c) { super(c); items = c.getItemRenderer(); }
    @Override public ResourceLocation getTextureLocation(Shot s) { return HazardRenderer.TEX; }
    @Override protected int getBlockLightLevel(Shot s, net.minecraft.core.BlockPos p) { return s.type() == 0 || s.type() == 4 ? super.getBlockLightLevel(s, p) : 15; }

    @Override public void render(Shot s, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        int ty = s.type(); float t = s.tickCount + pt; Vec3 v = s.getDeltaMovement(); Quaternionf cam = entityRenderDispatcher.cameraOrientation(); if (s.tickCount < 1 && entityRenderDispatcher.camera.getEntity().distanceToSqr(s) < 12) return;
        int col = switch (ty) { case 1, 7 -> 0xFF7A20; case 2 -> 0x86DCFF; case 3 -> 0x9AA8FF; case 5 -> 0xFFC85A; case 6 -> 0xFFD8D0; default -> 0; };
        float h = (float) Mth.atan2(v.x, v.z), q = (float) Mth.atan2(v.y, v.horizontalDistance());
        ps.pushPose(); ps.translate(0, 0.15, 0);
        if (col != 0) {
            VertexConsumer c = buf.getBuffer(BossFx.GLOW); Matrix4f m = ps.last().pose(); float len = Math.min(Math.min(3.4f, Math.min(t, 6) * (float) v.length()), Math.max(0.01f, (float) entityRenderDispatcher.camera.getPosition().distanceTo(s.position()) - 2)); // never back into the shooter's eyes
            Vector3f b = new Vector3f((float) v.x, (float) v.y, (float) v.z).normalize().mul(-len);
            boolean orb = ty < 4 || ty == 7; for (int k = 0; k < 3; k++) BossFx.beam(c, m, new Vector3f(), new Vector3f(b).mul((k + 1) / 3f), (orb ? 0.30f : 0.12f) * (1 - k * 0.25f), col, 0.35f);
            if (orb) { BossFx.orb(c, m, cam, 0, 0, 0, 0.95f + 0.08f * Mth.sin(t * 1.7f), col, 0.7f); BossFx.orb(c, m, cam, 0, 0, 0, 0.42f, 0xFFFFFF, 0.95f); if (ty == 3) for (int i = 0; i < 3; i++) { java.util.Random r = new java.util.Random((int) t * 31L + i + s.getId()); BossFx.bolt(c, m, new Vector3f(), new Vector3f(r.nextFloat() - .5f, r.nextFloat() - .5f, r.nextFloat() - .5f).mul(1.7f), 0.04f, r.nextInt(), 0.3f, 0xE8ECFF, 0.9f); } }
        }
        ps.mulPose(Axis.YP.rotation(h)); ps.mulPose(Axis.XP.rotation(-q));
        if (ty == 5) { ps.mulPose(Axis.XP.rotationDegrees(90)); ps.translate(0, -0.7, 0); HazardRenderer.prop("needle", ps, buf, light, 0.45f); }
        else if (ty == 6) { ps.mulPose(Axis.ZP.rotationDegrees(s.getId() * 47 % 50 - 25)); ps.mulPose(Axis.YP.rotationDegrees(t * 48)); HazardRenderer.prop("blade", ps, buf, light, 0.9f); }
        else if (ty == 0 || ty == 4 || ty == 2) { if (ty == 4) { ps.mulPose(Axis.XP.rotationDegrees(90)); ps.mulPose(Axis.ZP.rotationDegrees(t * 50)); } else ps.mulPose(Axis.XP.rotationDegrees(t * 22)); float k = ty == 2 ? 0.8f : 1.35f; ps.scale(k, k, k); items.renderStatic(s.getItem(), ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, ps, buf, s.level(), s.getId()); }
        ps.popPose(); super.render(s, yaw, pt, ps, buf, light);
    }
}
