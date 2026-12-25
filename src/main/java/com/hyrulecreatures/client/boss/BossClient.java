package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.*;
import com.hyrulecreatures.boss.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** Camera shake, particles that follow the bosses' moves, and the boss bar. */
@Mod.EventBusSubscriber(modid = HyruleCreatures.ID, value = Dist.CLIENT)
public final class BossClient {
    private static float shake; private static final Map<UUID, Float> GHOST = new HashMap<>();
    /** power 1 = a heavy slam right next to the camera; fades out over `range` blocks */
    public static void shake(Vec3 at, float power, float range) { var p = Minecraft.getInstance().player; if (p == null) return; float f = 1 - (float) p.position().distanceTo(at) / range; if (f > 0) shake = Math.min(1.6f, Math.max(shake, power * f)); }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent ev) {
        Minecraft mc = Minecraft.getInstance(); if (ev.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) return;
        shake *= 0.82f; if (shake < 0.01f) shake = 0; if (mc.level.getGameTime() % 200 == 0) GHOST.clear();
        for (var x : mc.level.entitiesForRendering()) {
            if (x instanceof BossMob b) { EntityRenderer<?> r = mc.getEntityRenderDispatcher().getRenderer(b); if (r instanceof BossRenderer br) effects(b, br.anim(b)); }
            else if (x instanceof HyruleMob h && h.atkKind() != null && h instanceof HyruleBiped hb && hb.species.scale >= 1.3 && h.atkTick() == h.atkKind().windup) switch (h.atkKind()) { case SMASH, STOMP, LEAP, AREA -> shake(h.position(), (float) Math.min(0.9, 0.22 * hb.species.scale), 16); default -> {} }
        }
    }
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles ev) {
        Minecraft mc = Minecraft.getInstance(); float a = shake * mc.options.screenEffectScale().get().floatValue(); if (a <= 0 || mc.player == null) return;
        double t = mc.player.tickCount + ev.getPartialTick(); ev.setPitch(ev.getPitch() + a * 2.4f * (float) Math.sin(t * 2.9)); ev.setYaw(ev.getYaw() + a * 1.5f * (float) Math.sin(t * 2.3 + 1)); ev.setRoll(ev.getRoll() + a * 2.0f * (float) Math.sin(t * 1.9 + 2));
    }

    private static void effects(BossMob e, BossAnim an) {
        var lv = e.level(); RandomSource r = e.getRandom(); int t = Math.round(an.moveTime(0)); if (e.deathTime == 44) shake(e.position(), 1.2f, 30);
        if (e.species == Species.KILN_CRAB && e.isAlive()) { Vector3f p = an.at(an.rig.bone("stack"), 1, 0); if (r.nextInt(3) == 0) lv.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, 0, 0.05, 0); if (e.phaseNow() > 0) lv.addParticle(ParticleTypes.LAVA, p.x, p.y, p.z, 0, 0, 0); }
        if (e.species == Species.LANTERN_RAY && r.nextInt(2) == 0) lv.addParticle(ParticleTypes.SNOWFLAKE, e.getRandomX(1), e.getRandomY(), e.getRandomZ(1), 0, -0.03, 0);
        if (e.species == Species.BELL_WARDEN && r.nextInt(6) == 0) lv.addParticle(ParticleTypes.CHERRY_LEAVES, e.getRandomX(0.8), e.getY() + 4.5, e.getRandomZ(0.8), 0, 0, 0);
        if (e.deathTime > 0 || e.isDown()) return;
        if (an.code() == BossMob.INTRO && t == 42 || an.code() == BossMob.PHASE && t == 34) shake(e.position(), 1.1f, 32);
        Move m = an.code() < BossMob.FIRST ? null : e.move(); if (m == null) return;
        if (m.hitsAt(t)) shake(e.position(), switch (m) { case STOMP, SCUTTLE -> 0.7f; case REAR, HAMMER, NOVA -> 1.2f; case DROP -> 1.5f; case TOLL -> 0.6f; case SNAP, GUST, FLAME -> 0.35f; case STRIKE, BEAMS -> 0.5f; default -> 0; }, 24);
        switch (m) {
            case FLAME -> {
                Vector3f p = an.at(an.rig.bone("head"), 0.8f, 0);
                if (t < 24) for (int i = 0; i < 3; i++) { double a = r.nextDouble() * 6.283; lv.addParticle(ParticleTypes.FLAME, p.x + Math.cos(a) * 1.6, p.y + r.nextDouble(), p.z + Math.sin(a) * 1.6, -Math.cos(a) * 0.12, 0, -Math.sin(a) * 0.12); }
                else if (t <= 66) { double y = Math.toRadians(e.getYRot() + 34 * Math.cos(Math.PI * (t - 26) / 20)); for (int i = 0; i < 16; i++) { double a = y + r.nextGaussian() * 0.11, v = 0.45 + r.nextDouble() * 0.35; lv.addParticle(i % 5 == 0 ? ParticleTypes.SMOKE : i % 7 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, p.x, p.y, p.z, -Math.sin(a) * v, -0.04 + r.nextGaussian() * 0.04, Math.cos(a) * v); } shake(e.position(), 0.18f, 14); }
            }
            case MORTAR -> { if (m.hitsAt(t)) { Vector3f p = an.at(an.rig.bone("stack"), 1, 0); lv.addParticle(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 0, 0, 0); for (int i = 0; i < 14; i++) lv.addParticle(ParticleTypes.FLAME, p.x, p.y, p.z, r.nextGaussian() * 0.08, 0.35 + r.nextDouble() * 0.4, r.nextGaussian() * 0.08); } }
            case SCUTTLE, DROP, HAMMER, REAR, STOMP -> { boolean on = m == Move.SCUTTLE ? t > 13 && t < 46 : t >= m.hits[0] && t < m.hits[0] + 3; if (on) { var st = lv.getBlockState(e.blockPosition().below()); double w = e.getBbWidth() * (m == Move.SCUTTLE ? 0.6 : 1); for (int i = 0; i < (m == Move.SCUTTLE ? 6 : 22); i++) { double x = e.getX() + r.nextGaussian() * w * 0.6, z = e.getZ() + r.nextGaussian() * w * 0.6; if (!st.isAir()) lv.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st), x, e.getY() + 0.2, z, 0, 0.35, 0); if (i % 4 == 0) lv.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, e.getY() + 0.2, z, r.nextGaussian() * 0.03, 0.02, r.nextGaussian() * 0.03); } } }
            case DIVE, CDIVE -> { if (t >= 18 && t < 46) for (int i = 0; i < 4; i++) lv.addParticle(m == Move.DIVE ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD, e.getRandomX(1), e.getRandomY(), e.getRandomZ(1), 0, 0, 0); }
            case BLINK -> { if (t == 10 || t == 14) for (int i = 0; i < 24; i++) lv.addParticle(ParticleTypes.END_ROD, e.getRandomX(0.6), e.getRandomY(), e.getRandomZ(0.6), r.nextGaussian() * 0.08, r.nextGaussian() * 0.08, r.nextGaussian() * 0.08); }
            case GUST -> { if (m.hitsAt(t)) for (int i = 0; i < 40; i++) { double a = Math.toRadians(e.getYRot()) + r.nextGaussian() * 0.32, v = 0.5 + r.nextDouble() * 0.6; lv.addParticle(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.6 + r.nextDouble() * 2, e.getZ(), -Math.sin(a) * v, 0, Math.cos(a) * v); } }
            case NOVA -> { if (t < 42) for (int i = 0; i < 5; i++) { double a = r.nextDouble() * 6.283, d = 7 + r.nextDouble() * 3; lv.addParticle(ParticleTypes.ELECTRIC_SPARK, e.getX() + Math.cos(a) * d, e.getY() + r.nextDouble() * 5, e.getZ() + Math.sin(a) * d, -Math.cos(a) * 0.6, 0, -Math.sin(a) * 0.6); } }
            default -> {}
        }
    }

    /** a wide bar with phase notches (50 % and 20 %) and a pale ghost that shows the damage just dealt */
    @SubscribeEvent public static void bar(CustomizeGuiOverlayEvent.BossEventProgress ev) {
        var b = ev.getBossEvent(); if (!(b.getName().getContents() instanceof TranslatableContents c) || !c.getKey().startsWith("entity." + HyruleCreatures.ID + ".")) return;
        ev.setCanceled(true); ev.setIncrement(24); GuiGraphics g = ev.getGuiGraphics(); int w = 220, x = (g.guiWidth() - w) / 2, y = ev.getY(); float p = b.getProgress(), gh = GHOST.getOrDefault(b.getId(), p); gh = gh < p ? p : Mth.lerp(0.04f, gh, p); GHOST.put(b.getId(), gh);
        int col = switch (b.getColor()) { case PURPLE -> 0xFFE0662A; case WHITE -> 0xFFE8364A; default -> 0xFFB8322E; }, dark = 0xFF000000 | (col >> 1 & 0x7F7F7F);
        g.fill(x - 2, y - 1, x + w + 2, y + 7, 0xC0100C08); g.fill(x - 1, y, x + w + 1, y + 6, 0xFF6E5630); g.fill(x, y + 1, x + w, y + 5, 0xFF1C1410);
        g.fill(x, y + 1, x + (int) (w * gh), y + 5, 0xFFF2E2B4); g.fillGradient(x, y + 1, x + (int) (w * p), y + 5, col, dark); g.fill(x, y + 1, x + (int) (w * p), y + 2, 0x50FFFFFF);
        for (float n : new float[]{0.5f, 0.2f}) { int q = x + (int) (w * n); g.fill(q, y - 1, q + 1, y + 7, p > n ? 0xFFE8C878 : 0xFF5A4A30); }
        for (int s = 0; s < 2; s++) { int q = s == 0 ? x - 6 : x + w + 5; for (int i = 0; i < 4; i++) g.fill(q - 3 + i, y + 2 - i, q + 4 - i, y + 4 + i, i == 3 ? 0xFFE8C878 : 0xFF8A6A34); }
        var f = Minecraft.getInstance().font; g.drawString(f, b.getName(), (g.guiWidth() - f.width(b.getName())) / 2, y - 10, 0xF4E6C2);
    }
}
