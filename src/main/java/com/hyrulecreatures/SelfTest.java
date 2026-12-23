package com.hyrulecreatures;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.*;
import java.util.*;

/** Dev only (-Pselftest): crafts every weapon, shoots every weak point with real arrows and, when a player is present, measures how hard each creature hits. */
public class SelfTest {
    record Aim(String name, Species s, int rank, String hand, double from, double height, boolean fire, boolean prime, boolean weak) {}
    // from: 1 = arrow comes from the front, -1 = from behind, 0 = from straight below
    static final List<Aim> AIMS = List.of(
        new Aim("belfry clapper", Species.BELL_WARDEN, 0, null, 1, .4, false, false, true),
        new Aim("belfry roof", Species.BELL_WARDEN, 0, null, 1, .85, false, false, false),
        new Aim("kiln door from behind", Species.KILN_CRAB, 0, null, -1, .55, false, false, true),
        new Aim("kiln crab front", Species.KILN_CRAB, 0, null, 1, .55, false, false, false),
        new Aim("loom, burning arrow", Species.LOOM_SHADE, 0, null, 1, .5, true, false, true),
        new Aim("loom, plain arrow", Species.LOOM_SHADE, 0, null, 1, .5, false, false, false),
        new Aim("ray lantern", Species.LANTERN_RAY, 0, null, 1, .7, false, false, true),
        new Aim("ray from behind", Species.LANTERN_RAY, 0, null, -1, .7, false, false, false),
        new Aim("orrery behind its rings", Species.STORM_ORRERY, 0, null, 1, .5, false, false, false),
        new Aim("paper, burning arrow", Species.PAPER_REGENT, 0, null, 1, .5, true, false, true),
        new Aim("lynel face", Species.LYNEL, 0, "lynel_sword", 1, .82, false, false, true),
        new Aim("lynel face while aiming bow", Species.LYNEL, 0, "lynel_bow", 1, .82, false, false, false),
        new Aim("lynel chest", Species.LYNEL, 0, "lynel_sword", 1, .45, false, false, false),
        new Aim("lynel back of head", Species.LYNEL, 0, "lynel_sword", -1, .82, false, false, false),
        new Aim("hinox eye", Species.HINOX, 0, null, 1, .72, false, false, true),
        new Aim("hinox belly", Species.HINOX, 0, null, 1, .35, false, false, false),
        new Aim("frox eye", Species.FROX, 0, null, 1, .72, false, false, true),
        new Aim("frox belly", Species.FROX, 0, null, 1, .25, false, false, false),
        new Aim("frox from behind", Species.FROX, 0, null, -1, .72, false, false, false),
        new Aim("talus ore", Species.TALUS, 0, null, 1, .9, false, false, true),
        new Aim("talus body", Species.TALUS, 0, null, 1, .4, false, false, false),
        new Aim("colgera spot, still iced", Species.COLGERA, 0, null, 0, 0, false, false, false),
        new Aim("colgera spot after fire arrow", Species.COLGERA, 0, null, 0, 0, false, true, true),
        new Aim("colgera back plate after fire arrow", Species.COLGERA, 0, null, 1, .8, false, true, false),
        new Aim("like like fire arrow", Species.LIKE_LIKE, 0, null, 1, .5, true, false, true),
        new Aim("like like plain arrow", Species.LIKE_LIKE, 0, null, 1, .5, false, false, false),
        new Aim("fire like fire arrow", Species.LIKE_LIKE, 1, null, 1, 0.5, true, false, false),
        new Aim("rock like in its crust, fire arrow", Species.LIKE_LIKE, 4, null, 1, 0.5, true, false, false),
        new Aim("blizzeta fire arrow", Species.BLIZZETA, 0, null, 1, 0.5, true, false, true),
        new Aim("blizzeta plain arrow", Species.BLIZZETA, 0, null, 1, 0.5, false, false, false),
        new Aim("evermean fire arrow", Species.EVERMEAN, 0, null, 1, 0.4, true, false, true),
        new Aim("evermean plain arrow", Species.EVERMEAN, 0, null, 1, 0.4, false, false, false),
        new Aim("demon dragon back", Species.DEMON_DRAGON, 0, null, 1, 0.9, false, false, true),
        new Aim("demon dragon side", Species.DEMON_DRAGON, 0, null, 1, 0.4, false, false, false),
        new Aim("dark beast flank", Species.DARK_BEAST_GANON, 0, null, -1, 0.5, false, false, true),
        new Aim("dark beast front", Species.DARK_BEAST_GANON, 0, null, 1, 0.5, false, false, false),
        new Aim("morpheel mouth closed", Species.MORPHEEL, 0, null, 1, 0.5, false, false, false));

    private int tick, idx = -1, step, fails, passes, sp = -1, hits; private float max, sum; private long firstHit;
    private HyruleBiped mob; private LivingEntity archer; private boolean done;

    static void check(SelfTest t, boolean ok, String what) { if (ok) t.passes++; else { t.fails++; System.out.println("SELFTEST FAIL " + what); } }

    private void recipes(ServerLevel lv) {
        int n = 0;
        for (var r : lv.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!r.getId().getNamespace().equals(HyruleCreatures.ID) || !(r instanceof ShapedRecipe sr)) continue;
            n++;
            var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
                public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) { return ItemStack.EMPTY; }
                public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; } }, 3, 3);
            for (int i = 0; i < sr.getIngredients().size(); i++) {
                var in = sr.getIngredients().get(i).getItems();
                if (in.length > 0) grid.setItem(i / sr.getWidth() * 3 + i % sr.getWidth(), in[0].copy());
            }
            var found = lv.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, grid, lv);
            check(this, found.size() == 1 && found.get(0).getId().equals(r.getId()), "recipe " + r.getId() + " crafts " + found.stream().map(x -> x.getId().toString()).toList());
        }
        System.out.println("SELFTEST recipes tried " + n);
    }

    private static void clear(ServerLevel lv) {
        List<Entity> all = new ArrayList<>(); lv.getEntities().getAll().forEach(all::add);
        for (Entity x : all) if (!(x instanceof ServerPlayer)) x.discard();
    }

    private void shoot(ServerLevel lv, Aim a, boolean fire) {
        Vec3 f = Vec3.directionFromRotation(0, mob.yBodyRot), aim = mob.position().add(0, mob.getBbHeight() * a.height, 0);
        Vec3 from = a.from == 0 ? mob.position().add(0, -5, 0) : aim.add(f.scale(a.from * 8));
        Arrow ar = new Arrow(lv, archer); ar.setPos(from); ar.setNoGravity(true); ar.setBaseDamage(1);
        Vec3 v = aim.subtract(from).normalize().scale(2.5); ar.setDeltaMovement(v);
        if (fire) ar.setSecondsOnFire(20);
        lv.addFreshEntity(ar);
    }

    @SubscribeEvent public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || done) return;
        ServerLevel lv = e.getServer().overworld(); tick++;
        ServerPlayer pl = lv.players().isEmpty() ? null : lv.players().get(0);
        if (tick < 60) return;
        BlockPos o = new BlockPos(0, 100, 0);
        if (tick == 60) {
            lv.setChunkForced(0, 0, true); lv.setChunkForced(-1, 0, true); lv.setChunkForced(0, -1, true); lv.setChunkForced(-1, -1, true);
            lv.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, e.getServer());
            recipes(lv); return;
        }
        if (tick < 100) return;
        if (tick == 100) clear(lv); // leftovers of an aborted run would catch the arrows
        if (pl == null && tick <= 125) { rally(lv, o); return; }
        if (pl == null && idx < AIMS.size()) { aims(lv, o); return; }
        if (pl == null || sp >= Species.values().length) { System.out.println("SELFTEST DONE pass " + passes + " fail " + fails); done = true; if (e.getServer().isDedicatedServer()) e.getServer().halt(false); return; }
        fight(lv, pl);
    }

    /** the orrery's bolt, batted back by a player, must fly home and stun it */
    private void rally(ServerLevel lv, BlockPos o) {
        if (tick == 101) {
            mob = ModRegistry.TYPES.get(Species.STORM_ORRERY).get().create(lv); mob.setPos(o.getX() + .5, o.getY(), o.getZ() + .5); mob.setNoGravity(true); mob.setNoAi(true); mob.setHealth(max = mob.getMaxHealth()); lv.addFreshEntity(mob);
            var bolt = new Shot(lv, mob, 3, new ItemStack(ModRegistry.shotItem(3)), 10); bolt.setPos(o.getX() + .5, o.getY() + 3, o.getZ() + 9); lv.addFreshEntity(bolt);
            var fp = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(lv);
            check(this, bolt.hurt(lv.damageSources().playerAttack(fp), 1) && bolt.getOwner() == fp, "bolt can be batted back");
            check(this, !bolt.hurt(lv.damageSources().playerAttack(fp), 1), "own bolt cannot be batted twice");
        }
        if (tick == 125) { check(this, mob.isDown() && mob.getHealth() < max, "batted bolt stuns the orrery: down=" + mob.isDown() + " hp " + max + "->" + mob.getHealth()); mob.discard(); mob = null; }
    }

    private void aims(ServerLevel lv, BlockPos o) {
        if (step == 0) {
            if (mob != null) mob.discard();
            if (++idx >= AIMS.size()) { mob = null; return; }
            Aim a = AIMS.get(idx);
            if (archer == null) { archer = EntityType.IRON_GOLEM.create(lv); archer.setPos(20, 150, 20); archer.setNoGravity(true); ((Mob) archer).setNoAi(true); lv.addFreshEntity(archer); }
            mob = ModRegistry.TYPES.get(a.s).get().create(lv); mob.setRank(a.rank); mob.setPos(o.getX() + .5, o.getY(), o.getZ() + .5);
            mob.setNoGravity(true); mob.setNoAi(true); mob.yBodyRot = 0; mob.setHealth(mob.getMaxHealth());
            if (a.hand != null) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(HyruleCreatures.ID, a.hand))));
            lv.addFreshEntity(mob);
        }
        Aim a = AIMS.get(idx);
        if (step == 5 && a.prime) { var b = new Aim("", a.s, 0, null, 0, 0, true, false, false); shoot(lv, b, true); }
        if (step == 30) { max = mob.getHealth(); shoot(lv, a, a.fire); }
        if (step == 40) {
            check(this, mob.getHealth() < max, a.name + ": arrow did not hit");
            check(this, mob.isDown() == a.weak, a.name + ": stunned=" + mob.isDown() + " expected " + a.weak + " hp " + max + "->" + mob.getHealth());
            System.out.println("SELFTEST AIM " + a.name + " stunned=" + mob.isDown() + " hp " + max + "->" + mob.getHealth());
            step = 0; return;
        }
        step++;
    }

    // ---- a real player in full iron armour stands still for 8 s per creature
    private void fight(ServerLevel lv, ServerPlayer pl) {
        if (sp < 0 || step >= (System.getProperty("hc.selftest").isEmpty() ? 160 : 400)) {
            if (sp >= 0) { System.out.printf("SELFTEST FIGHT %s hits=%d max=%.1f total=%.1f first=%d%n", Species.values()[sp].id, hits, max, sum, firstHit); 
                clear(lv); }
            var only = System.getProperty("hc.selftest").split(",");
            do sp++; while (sp < Species.values().length && !only[0].isEmpty() && !Arrays.asList(only).contains(Species.values()[sp].id));
            if (sp >= Species.values().length) return;
            hits = 0; max = sum = 0; firstHit = -1; step = 0;
            pl.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); pl.removeAllEffects(); pl.clearFire(); pl.setTicksFrozen(0);
            Item[] ar = {Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.IRON_CHESTPLATE, Items.IRON_HELMET};
            EquipmentSlot[] sl = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            for (int i = 0; i < 4; i++) pl.setItemSlot(sl[i], new ItemStack(ar[i]));
            int y = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 40);
            pl.teleportTo(0.5, y, 40.5); pl.setHealth(20);
            HyruleBiped m = ModRegistry.TYPES.get(Species.values()[sp]).get().create(lv);
            m.moveTo(0.5, y, 40.5 + (m.species.speed == 0 ? 3 : 6) + m.getBbWidth() / 2, 180, 0); m.setRank(0); m.finalizeSpawn(lv, lv.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
            m.setTarget(pl); lv.addFreshEntity(m); mob = m;
        }
        pl.setHealth(20); pl.getFoodData().setFoodLevel(20); step++;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public void onDamage(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer) || sp < 0) return;
        if (e.getSource().getEntity() != null) { hits++; max = Math.max(max, e.getAmount()); if (firstHit < 0) firstHit = step; }
        sum += e.getAmount(); e.setAmount(Math.min(e.getAmount(), 1));
    }
}
