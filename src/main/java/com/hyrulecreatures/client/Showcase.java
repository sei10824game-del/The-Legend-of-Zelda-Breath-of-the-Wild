package com.hyrulecreatures.client;

import com.hyrulecreatures.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Dev tool (-Phc.showcase): client-side-only lineup that screenshots each creature/pose. */
@Mod.EventBusSubscriber(modid = HyruleCreatures.ID, value = Dist.CLIENT)
public class Showcase {
    record Shot(String name, Species s, int rank, String weapon, String shield, AttackKind k, int t, int down, boolean guard, int aux) {}
    static final List<Shot> SHOTS = new ArrayList<>();
    static {
        Species B = Species.BOKOBLIN;
        SHOTS.add(new Shot("bokoblin_idle_side", B, 0, "boko_club", null, null, 0, 0, false, 0));
        SHOTS.add(new Shot("bokoblin_SMASH_side", B, 0, "boko_club", null, AttackKind.SMASH, 14, 0, false, 0));
        SHOTS.add(new Shot("bokoblin_idle", B, 0, "boko_club", null, null, 0, 0, false, 0));
        for (AttackKind k : new AttackKind[]{AttackKind.SMASH, AttackKind.CHOP, AttackKind.SLASH, AttackKind.LEAP, AttackKind.CHARGE, AttackKind.BASH})
            for (int ph = 0; ph < 3; ph++) {
                int t = ph == 0 ? k.windup : ph == 1 ? k.hits[0] : (k.hits[0] + k.total) / 2;
                SHOTS.add(new Shot("bokoblin_" + k + "_" + ph, B, 0, k == AttackKind.BASH ? "boko_club" : "boko_club", "boko_shield", k, t, 0, false, 0));
            }
        for (int ph = 0; ph < 3; ph++) {
            AttackKind k = AttackKind.MULTI; int[] T = {8, 12, 15};
            SHOTS.add(new Shot("bokoblin_MULTI_" + ph, B, 0, "boko_spear", null, k, T[ph], 0, false, 0));
            k = AttackKind.THRUST;
            SHOTS.add(new Shot("bokoblin_THRUST_" + ph, B, 0, "boko_spear", null, k, new int[]{10, 13, 17}[ph], 0, false, 0));
        }
        SHOTS.add(new Shot("bokoblin_guard", B, 0, "boko_club", "boko_shield", null, 0, 0, true, 0));
        SHOTS.add(new Shot("bokoblin_down", B, 0, "boko_club", null, null, 0, 40, false, 0));
        for (Species s : Species.values()) {
            if (s == B) continue;
            SHOTS.add(new Shot(s.id + "_idle", s, 0, null, null, null, 0, 0, false, 0));
            if (!s.id.equals("lynel") && !s.id.equals("moblin") && !s.id.equals("hinox") && !s.id.equals("lizalfos") && !s.id.equals("octorok") && !s.id.equals("talus")) SHOTS.add(new Shot(s.id + "_side", s, 0, null, null, null, 0, 0, false, 0));
            AttackKind k = s.attack == AttackKind.SHOOT ? AttackKind.SHOOT : s == Species.GUARDIAN ? AttackKind.BEAM : s.attack;
            SHOTS.add(new Shot(s.id + "_atk", s, 0, null, null, k, k.hits[0], 0, false, 0));
        }
        SHOTS.add(new Shot("stalkoblin_headless", Species.STALKOBLIN, 0, "boko_club", null, null, 0, 0, false, 1));
        SHOTS.add(new Shot("stalmoblin_headless_atk", Species.STALMOBLIN, 0, "moblin_club", null, AttackKind.SMASH, 17, 0, false, 1));
        SHOTS.add(new Shot("guardian_legs_broken", Species.GUARDIAN, 0, null, null, null, 0, 0, false, 0b00110101));
        SHOTS.add(new Shot("moblin_SPIN", Species.MOBLIN, 0, "moblin_club", null, AttackKind.SPIN, 20, 0, false, 0));
        SHOTS.add(new Shot("hinox_STOMP", Species.HINOX, 0, "moblin_club", null, AttackKind.STOMP, 20, 0, false, 0));
        for (Species q : new Species[]{Species.LYNEL, Species.MOBLIN, Species.HINOX, Species.LIZALFOS, Species.OCTOROK, Species.TALUS})
            SHOTS.add(new Shot(q.id + "_side", q, 0, null, null, null, 0, 0, false, 0));
        SHOTS.add(new Shot("lynel_STOMP", Species.LYNEL, 0, "lynel_crusher", null, AttackKind.STOMP, 14, 0, false, 0));
        SHOTS.add(new Shot("lynel_CHARGE", Species.LYNEL, 0, "lynel_crusher", null, AttackKind.CHARGE, 22, 0, false, 0));
        SHOTS.add(new Shot("gibdo_LEAP", Species.GIBDO, 0, null, null, AttackKind.LEAP, 14, 0, false, 0));
        SHOTS.add(new Shot("talus_STOMP", Species.TALUS, 0, null, null, AttackKind.STOMP, 14, 0, false, 0));
        for (Species f : Species.values())
            { if (f.flies || f.id.startsWith("guardian")) SHOTS.add(new Shot(f.id + "_face", f, 0, null, null, null, 0, 0, false, 0)); }
        for (Species f : new Species[]{Species.BOKOBLIN, Species.MOBLIN, Species.LIZALFOS, Species.LYNEL, Species.HINOX, Species.BOSS_BOKOBLIN, Species.GIBDO, Species.STALHORSE, Species.OCTOROK, Species.KEESE})
            SHOTS.add(new Shot(f.id + "_face_side", f, 0, null, null, null, 0, 0, false, 0));
        SHOTS.add(new Shot("gumarm_atk_side", Species.GUMARM, 0, null, null, Species.GUMARM.attack, Species.GUMARM.attack.hits[0], 0, false, 0));
        SHOTS.add(new Shot("gumarm_idle", Species.GUMARM, 0, null, null, null, 0, 0, false, 0));
        SHOTS.add(new Shot("lynel_STOMP_side", Species.LYNEL, 0, "lynel_crusher", null, AttackKind.STOMP, 14, 0, false, 0));
        SHOTS.add(new Shot("lynel_CHARGE_side", Species.LYNEL, 0, "lynel_crusher", null, AttackKind.CHARGE, 22, 0, false, 0));
        SHOTS.add(new Shot("gibdo_LEAP_side", Species.GIBDO, 0, null, null, AttackKind.LEAP, 14, 0, false, 0));
        SHOTS.add(new Shot("hinox_STOMP_side", Species.HINOX, 0, "moblin_club", null, AttackKind.STOMP, 14, 0, false, 0));
        for (Species q : new Species[]{Species.HORRIBLIN, Species.CHUCHU}) for (String v : new String[]{"_cling", "_cling_side", "_cling_quarter"})
            SHOTS.add(new Shot(q.id + v, q, 0, null, null, null, 0, 0, false, 0));
        for (Species q : new Species[]{Species.MUCKTOROK, Species.STALLORD, Species.STORM_ORRERY, Species.PAPER_REGENT}) for (String v : new String[]{"_shed", "_shed_quarter"})
            SHOTS.add(new Shot(q.id + v, q, 0, null, null, null, 0, 0, false, HyruleBiped.SHED));
        SHOTS.add(new Shot("evermean_tree", Species.EVERMEAN, 0, null, null, null, 0, 0, false, 0));
        SHOTS.add(new Shot("lynel_SMASH", Species.LYNEL, 0, "lynel_crusher", null, AttackKind.SMASH, 17, 0, false, 0));
    }

    static float faceAim(Species s) { return switch (s) { case LIZALFOS -> 0.36f; case FROX -> 0.8f; case GLOOM_HANDS -> 0.7f; case MOLDUGA -> 0.5f; case MOLDUKING -> 0.6f; case TENTALUS -> 0.7f; case DODONGO -> 0.55f; case DON_GERAR -> 0.65f; case STALHORSE -> 0.85f; case GLEEOK, ARGOROK -> 0.95f; default -> 0.58f; }; }
    static double faceDist(Species s) { return switch (s) { case FROX, GLOOM_HANDS, TENTALUS -> 1.8; case MOLDUGA, MOLDUKING, DODONGO, DON_GERAR -> 1.5; case STALHORSE -> 1.4; case GLEEOK, ARGOROK, AERALFOS -> 0.55; default -> 1; }; }
    static int tick = 0, idx = -1, phase = 0;
    static HyruleBiped cur;
    static com.hyrulecreatures.StalHead head;

    static int btick = 0;
    static String spawnCmd() {
        String id = System.getProperty("hc.beam", "guardian"); if (id.equals("true") || id.isEmpty()) id = "guardian";
        String nbt = switch (id) {
            case "stalkoblin" -> "{Rank:0}";
            case "bokoblin" -> "{Rank:0,HandItems:[{id:\"hyrulecreatures:boko_club\",Count:1b},{id:\"hyrulecreatures:boko_shield\",Count:1b}]}";
            case "lizalfos" -> "{Rank:0,HandItems:[{id:\"hyrulecreatures:lizal_boomerang\",Count:1b},{}]}";
            default -> "{Rank:0}";
        };
        String y = id.equals("gleeok") || id.equals("wizzrobe") ? "~2" : "~";
        return "execute as @a at @s run summon hyrulecreatures:" + id + " ~ " + y + " ~" + (id.equals("bokoblin") ? 9 : id.startsWith("frog") ? 10 : 16) + " " + nbt;
    }
    /** -Pbeam: spawn a real Guardian on the integrated server and screenshot its lock-on / beam / explosion. */
    static void beamTick(Minecraft mc) {
        var srv = mc.getSingleplayerServer();
        if (srv == null || mc.player == null) return;
        btick++;
        mc.options.hideGui = true;
        if (btick == 100) srv.execute(() -> {
            var src = srv.createCommandSourceStack().withSuppressedOutput();
            for (String c : new String[]{"gamemode survival @a", "effect give @a minecraft:resistance 999 255 true", "time set day", "weather clear", "gamerule doMobGriefing true",
                    spawnCmd()})
                srv.getCommands().performPrefixedCommand(src, c);
        });
        if (btick > 110 && btick % 5 == 0 && btick < 400)
            Screenshot.grab(mc.gameDirectory, String.format("beam_%03d.png", (btick - 110) / 5), mc.getMainRenderTarget(), msg -> {});
        if (btick >= 410) { System.out.println("BEAM_DONE"); mc.stop(); }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (System.getProperty("hc.beam") != null && e.phase == TickEvent.Phase.END) { beamTick(Minecraft.getInstance()); return; }
        if (!Boolean.getBoolean("hc.showcase") || e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        ClientLevel lv = mc.level;
        tick++;
        mc.options.hideGui = true;
        if (tick == 20 && mc.getSingleplayerServer() != null) mc.getSingleplayerServer().execute(() -> {
            var srv = mc.getSingleplayerServer(); var src = srv.createCommandSourceStack().withSuppressedOutput();
            for (String c : new String[]{"gamerule doMobSpawning false", "time set day", "effect give @a minecraft:resistance 99999 255 true", "kill @e[type=!player]"})
                srv.getCommands().performPrefixedCommand(src, c);
        });
        if (tick < 120) return;
        if (idx < 0) { // -Pshowcase=a,b: only those species (all ranks, plus a three-quarter view)
            var only = java.util.Set.of(System.getProperty("hc.only", "").split(","));
            if (java.util.Arrays.stream(Species.values()).anyMatch(s -> only.contains(s.id))) {
                SHOTS.removeIf(s -> !only.contains(s.s.id));
                for (Species s : Species.values()) if (only.contains(s.id)) for (int r = 0; r <= s.maxRank(); r++) for (String v : new String[]{"_idle", "_side", "_quarter"})
                    SHOTS.add(new Shot(s.id + "_r" + r + v, s, r, null, null, null, 0, 0, false, 0));
            }
        }
        if (phase == 0) { // set up next shot
            if (cur != null) cur.discard();
            if (head != null) { head.discard(); head = null; }
            idx++;
            if (idx >= SHOTS.size()) { System.out.println("SHOWCASE_DONE"); mc.stop(); return; }
            Shot sh = SHOTS.get(idx);
            HyruleBiped m = ModRegistry.TYPES.get(sh.s).get().create(lv);
            boolean face = sh.name().contains("_face");
            double dm = face ? faceDist(sh.s) : 1;
            double dist = face ? (1.6 + sh.s.h * 0.55) * dm : 3.5 + sh.s.h * 1.5;
            Vec3 p = mc.player.position();
            mc.player.setYRot(0); mc.player.setXRot(0);
            float yaw = sh.name().endsWith("_side") ? 90 : sh.name().endsWith("_quarter") ? 140 : 180;
            m.moveTo(p.x, p.y + (sh.s.flies ? 1.2 : 0), p.z + dist, yaw, 0);
            m.setYBodyRot(yaw); m.setYHeadRot(yaw); m.setRank(sh.rank);
            if (sh.weapon != null) m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(HyruleCreatures.ID, sh.weapon))));
            if (sh.shield != null) m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(HyruleCreatures.ID, sh.shield))));
            m.debugPose(sh.k, sh.t, sh.down, sh.guard, sh.aux);
            boolean cling = sh.name().contains("_cling");
            net.minecraft.core.BlockPos c0 = net.minecraft.core.BlockPos.containing(p.x, p.y + 6, p.z + dist);
            for (var b : net.minecraft.core.BlockPos.betweenClosed(c0.offset(-3, 0, -3), c0.offset(3, 0, 3)))
                lv.setBlock(b, (cling ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 18);
            if (sh.name().endsWith("_tree")) m.debugCling();
            if (cling) { m.debugCling(); m.setPos(p.x, c0.getY() - m.getBbHeight(), p.z + dist); m.setOldPosAndRot(); }
            lv.putNonPlayerEntity(9000 + idx, m);
            cur = m;
            if (sh.aux == 1) { // show the loose skull beside the body
                HyruleBiped body = m;
                com.hyrulecreatures.StalHead h = new com.hyrulecreatures.StalHead(lv, body);
                h.moveTo(p.x + 1.4, p.y, p.z + dist, 0, 0);
                lv.putNonPlayerEntity(9500 + idx, h); head = h;
            }
            float mid = face ? cur.getBbHeight() * (sh.name().endsWith("_side") && sh.s != Species.STALHORSE ? faceAim(sh.s) * 0.7f : faceAim(sh.s)) + (sh.s.flies ? 1.2f : 0f) : sh.name().contains("_cling") ? (float) (cur.getY(0.5) - p.y) : sh.s.h * 0.5f;
            mc.player.setXRot((float) Math.toDegrees(Math.atan((1.62 - mid) / dist)));
            phase = 1; return;
        }
        if (cur != null) { // hold pose constant (client tick would not advance attack state)
            Shot sh = SHOTS.get(idx); cur.debugPose(sh.k, sh.t, sh.down, sh.guard, sh.aux);
        }
        phase++;
        if (phase == 8) Screenshot.grab(mc.gameDirectory, SHOTS.get(idx).name() + ".png", mc.getMainRenderTarget(), msg -> {});
        if (phase >= 12) phase = 0;
    }
}
