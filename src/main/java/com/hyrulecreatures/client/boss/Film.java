package com.hyrulecreatures.client.boss;

import com.hyrulecreatures.*;
import com.hyrulecreatures.boss.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** dev only: -Pfilm=kiln_crab:snap,flame,phase (more bosses after a semicolon) plays those states of a real boss against a villager and saves a frame every few ticks */
@Mod.EventBusSubscriber(modid = HyruleCreatures.ID, value = Dist.CLIENT)
public final class Film {
    private static final String ARG = System.getProperty("hc.film"); private static int t, scene = -1, st, film; private static BossMob boss; private static Vec3 o; private static List<String> list; private static Species sp;

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent ev) {
        Minecraft mc = Minecraft.getInstance(); if (ARG == null || ev.phase != TickEvent.Phase.END || mc.player == null || mc.getSingleplayerServer() == null) return;
        var srv = mc.getSingleplayerServer(); mc.options.hideGui = !ARG.endsWith("!"); t++;
        if (ARG.equals("relics")) { relics(mc, srv); return; }
        if (t == 20) {
            String[] a = ARG.replace("!", "").split(";")[film].split(":"); for (Species s : Species.values()) if (s.id.equals(a[0])) sp = s; list = new ArrayList<>();
            if (a.length > 1) list.addAll(List.of(a[1].split(","))); else { list.add("intro"); for (Move m : Move.values()) if (m.species == sp && m.phase <= 0) list.add(m.name().toLowerCase(Locale.ROOT)); list.add("walk"); list.add("phase"); for (Move m : Move.values()) if (m.species == sp && m.phase > 0) list.add(m.name().toLowerCase(Locale.ROOT)); list.add("down"); list.add("death"); }
            srv.execute(() -> { var src = srv.createCommandSourceStack().withSuppressedOutput(); for (String c : new String[]{"gamerule doMobSpawning false", "time set " + (a.length > 2 ? a[2] : "3000"), "weather clear", "gamemode spectator @a", "kill @e[type=!player]"}) srv.getCommands().performPrefixedCommand(src, c); });
        }
        if (t < 100) return;
        if (t == 100) srv.execute(() -> {
            var sl = srv.overworld(); var p = srv.getPlayerList().getPlayers().get(0); int gx = 60, gz = 60; o = new Vec3(gx + .5, sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), gz + .5);
            boss = (BossMob) ModRegistry.TYPES.get(sp).get().create(sl); boss.puppet = true; boss.moveTo(o.x, o.y + (sp.flies ? 2 : 0), o.z, 150, 0); boss.setPersistenceRequired(); sl.addFreshEntity(boss);
            var v = net.minecraft.world.entity.EntityType.VILLAGER.create(sl); v.setNoAi(true); v.moveTo(o.x + 3, o.y, o.z - 7, 0, 0); v.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024); v.setHealth(1024); sl.addFreshEntity(v); boss.setTarget(v);
            double d = 4.5 + sp.h * .7; p.teleportTo(sl, o.x - d * .75, o.y + 1.4, o.z - d, -36.9f, -4);
        });
        if (boss == null || t < 130) return;
        if (scene < 0 || st > len(list.get(scene))) { scene++; st = 0; if (scene >= list.size()) { if (++film < ARG.split(";").length) { t = 19; scene = -1; boss = null; return; } System.out.println("FILM_DONE"); mc.stop(); return; } String s = list.get(scene); srv.execute(() -> start(s)); return; }
        st++; if (st % 4 == 1) { String f = String.format("film_%s_%02d_%s_%03d.png", sp.id, scene, list.get(scene), st); Screenshot.grab(mc.gameDirectory, f, mc.getMainRenderTarget(), m -> {}); }
        if (list.get(scene).equals("walk")) srv.execute(() -> { double a = st * 0.035; boss.getMoveControl().setWantedPosition(o.x + Math.sin(a) * 5, o.y, o.z - 5 + Math.cos(a) * 5, 1); boss.setYRot((float) Math.toDegrees(-a) - 90); });
    }
    /** each relic in the hand (third and first person) and right after a right-click, with zombies around */
    private static void relics(Minecraft mc, net.minecraft.client.server.IntegratedServer srv) {
        if (t < 60) return; int i = (t - 60) / 60, k = (t - 60) % 60; var six = Arrays.stream(Species.values()).filter(Species::original).toList(); if (i >= 6) { System.out.println("FILM_DONE"); mc.stop(); return; } String id = RelicItem.id(six.get(i));
        if (k == 0) srv.execute(() -> { var src = srv.createCommandSourceStack().withSuppressedOutput(); for (String c : new String[]{"gamerule doMobSpawning false", "time set 3000", "weather clear", "kill @e[type=!player]", "gamemode creative @a", "tp @a 60.5 -60 60.5 0 8", "item replace entity @a weapon.mainhand with hyrulecreatures:" + id, "summon husk 60.5 -60 65.5 {NoAI:1b,Rotation:[180f,0f]}", "summon husk 57.5 -60 66.5 {NoAI:1b,Rotation:[180f,0f]}", "summon husk 63.5 -60 66.5 {NoAI:1b,Rotation:[180f,0f]}"}) srv.getCommands().performPrefixedCommand(src, c); });
        mc.options.setCameraType(k < 24 ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON); mc.options.hideGui = k < 24; if (k < 24) mc.player.yBodyRot = 60; // the hand is part of the GUI
        if (k == 36) mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        if (k == 22 || k == 34 || k == 39 || k == 43) Screenshot.grab(mc.gameDirectory, String.format("film_relics_%02d_%s_%03d.png", i, id, k), mc.getMainRenderTarget(), m -> {});
    }
    private static int len(String s) { for (Move m : Move.values()) if (m.name().equalsIgnoreCase(s)) return m.total + 6; return s.equals("walk") ? 90 : s.equals("idle") ? 60 : s.equals("death") ? 92 : 78; }
    private static void start(String s) {
        if (!s.equals("none")) { boss.setPos(o.x, o.y + (boss.flying() ? 2 : 0), o.z); boss.setYRot(155); } boss.setDeltaMovement(Vec3.ZERO);
        switch (s) { case "intro" -> boss.begin(BossMob.INTRO); case "phase" -> boss.setHealth(boss.getMaxHealth() * .45f); case "down" -> boss.debugPose(null, 0, HyruleMob.DOWN_TIME, false, boss.phaseNow() | HyruleBiped.SHED); case "death" -> boss.kill(); case "walk", "idle" -> boss.begin(0); default -> boss.play(Move.valueOf(s.toUpperCase(Locale.ROOT))); }
    }
}
