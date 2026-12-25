package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.*;
import com.hyrulecreatures.boss.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class BossRenderer extends EntityRenderer<HyruleBiped> {
    private static final ResourceLocation DISSOLVE = new ResourceLocation("textures/entity/enderdragon/dragon_exploding.png");
    private final Rig rig; private final ResourceLocation tex, glow;

    public BossRenderer(EntityRendererProvider.Context ctx, Species s) {
        super(ctx); rig = new Rig(s.id); shadowRadius = s.w * 0.55f; shadowStrength = 0.8f;
        tex = new ResourceLocation(HyruleCreatures.ID, "textures/entity/boss/" + s.id + ".png"); glow = new ResourceLocation(HyruleCreatures.ID, "textures/entity/boss/" + s.id + "_glow.png");
    }
    @Override public ResourceLocation getTextureLocation(HyruleBiped e) { return tex; }

    BossAnim anim(BossMob b) { BossAnim a = b.anim instanceof BossAnim x && x.rig == rig ? x : new BossAnim(rig, b); b.anim = a; a.step(); return a; }

    @Override public void render(HyruleBiped mob, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        BossMob e = (BossMob) mob; BossAnim an = anim(e); an.pose(pt, true); Species s = e.species;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot))); ps.scale(-s.scale, -s.scale, s.scale); ps.translate(0, -1.5, 0); ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        float t = an.moveTime(pt); Move mv = an.code() < BossMob.FIRST ? null : e.move(); boolean dying = e.deathTime > 0;
        float warn = mv != null && !dying ? Mth.clamp(1 - Math.abs(t - mv.hits[0] + 3) / 4, 0, 1) * 0.4f : 0; // a pale flash just before the first blow
        int ov = OverlayTexture.pack(OverlayTexture.u(warn), OverlayTexture.v(e.hurtTime > 0 && !dying));
        float gone = dying ? Mth.clamp((e.deathTime + pt - 54) / 34, 0, 1) : 0;
        if (gone > 0) { rig.draw(ps, buf.getBuffer(RenderType.dragonExplosionAlpha(DISSOLVE)), an.m, -1, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, gone); rig.draw(ps, buf.getBuffer(RenderType.entityDecal(tex)), an.m, -1, light, ov, 1, 1, 1, 1); }
        else rig.draw(ps, buf.getBuffer(RenderType.entityCutoutNoCull(tex)), an.m, -1, light, ov, 1, 1, 1, 1);
        float beat = 0.86f + 0.14f * Mth.sin((e.tickCount + pt) * (e.phaseNow() > 0 ? 0.35f : 0.12f)), g = (e.isDown() ? 0.35f + 0.25f * Mth.sin(e.tickCount * 0.9f) : beat) * (1 - gone), rage = e.phaseNow() > 0 ? 0.75f : 1; // hotter light once enraged
        if (g > 0.02f) rig.draw(ps, buf.getBuffer(RenderType.eyes(glow)), an.m, -1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, Math.min(1, g * 1.05f), g * rage, g * rage * rage, 1);
        ps.popPose();
        BossFx.draw(an, pt, ps, buf, entityRenderDispatcher.cameraOrientation());
        super.render(mob, yaw, pt, ps, buf, light);
    }
}
