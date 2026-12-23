package com.hyrulecreatures;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import javax.annotation.Nullable;

/** Data-driven creature (Bokoblin, Moblin, Lizalfos, ...). */
public class HyruleBiped extends HyruleMob {
    public final Species species;
    private static final java.util.Map<Species, String[]> SHIELDS = java.util.Map.of(
            Species.BOKOBLIN, new String[]{"boko_shield", "spiked_boko_shield", "dragonbone_boko_shield", "knights_shield", "royal_shield"},
            Species.HORRIBLIN, new String[]{"boko_shield", "spiked_boko_shield", "dragonbone_boko_shield", "knights_shield", "royal_shield"},
            Species.STALKOBLIN, new String[]{"boko_shield", "spiked_boko_shield", "dragonbone_boko_shield", "dragonbone_boko_shield", "dragonbone_boko_shield"},
            Species.SOLDIER_CONSTRUCT, new String[]{"soldiers_shield", "knights_shield", "royal_shield", "royal_shield", "hylian_shield"},
            Species.GUARDIAN_SCOUT_1, new String[]{"guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield"},
            Species.GUARDIAN_SCOUT_2, new String[]{"guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield"},
            Species.GUARDIAN_SCOUT_4, new String[]{"guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield", "guardian_shield"},
            Species.FIREBLIGHT_GANON, new String[]{"royal_shield", "royal_shield", "royal_shield", "royal_shield", "royal_shield"},
            Species.YIGA_BLADEMASTER, new String[]{"soldiers_shield", "knights_shield", "knights_shield", "royal_shield", "royal_shield"});
    private static final java.util.Map<Species, String[]> SHIELDS2 = java.util.Map.of(
            Species.STALFOS, new String[]{"stalfos_sword", "stalfos_sword", "stalfos_sword", "stalfos_sword", "stalfos_sword"}, // dual-wield
            Species.CURSED_BOKOBLIN, new String[]{"boko_shield", "spiked_boko_shield", "dragonbone_boko_shield", "knights_shield", "royal_shield"},
            Species.GHIRAHIM, new String[]{"royal_shield", "royal_shield", "royal_shield", "royal_shield", "royal_shield"},
            Species.BULBLIN, new String[]{"bulblin_shield", "bulblin_shield", "bulblin_shield", "bulblin_shield", "bulblin_shield"},
            Species.DARK_NUT, new String[]{"dark_nut_shield", "dark_nut_shield", "dark_nut_shield", "dark_nut_shield", "dark_nut_shield"},
            Species.DINOLFOS, new String[]{"dinolfos_shield", "dinolfos_shield", "dinolfos_shield", "dinolfos_shield", "dinolfos_shield"},
            Species.ZANT, new String[]{"zant_sword", "zant_sword", "zant_sword", "zant_sword", "zant_sword"}); // dual scimitars
    private static final int[] RANK_WEIGHT = {50, 28, 14, 7, 1};

    static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> CLING = net.minecraft.network.syncher.SynchedEntityData.defineId(HyruleBiped.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(CLING, false); }
    public boolean isClinging() { return entityData.get(CLING); }
    public void debugCling() { entityData.set(CLING, true); setNoGravity(true); }
    /** Horriblin/Chuchu ambush: hangs from a ceiling or tree until a foe comes close or it is hit, then drops. */
    private boolean solid(net.minecraft.world.level.LevelReader lv, BlockPos p) { return !lv.getBlockState(p).getCollisionShape(lv, p).isEmpty(); }
    private void cling(net.minecraft.world.level.LevelReader lv) {
        int head = Mth.ceil(getBbHeight()), up = head;
        while (up < head + 8 && !solid(lv, blockPosition().above(up))) up++;
        if (up == head + 8 || up == head) return; // open sky, or no room to drop
        setPos(getX(), blockPosition().getY() + up - getBbHeight(), getZ());
        entityData.set(CLING, true); setNoGravity(true); setNoAi(true);
    }
    /** Igneo (rank 3) and Frost (rank 4) Talus hurt whoever touches them; the opposite element neutralises the body for a while. */
    private int cooled;
    private int talusElement() { if (species == Species.PEBBLIT) return cooled <= 0 ? rank() : 0; return species == Species.TALUS && cooled <= 0 ? rank() == 3 ? 1 : rank() == 4 ? 2 : 0 : 0; }
    private static void ignite(LivingEntity e, int el) {
        if (el == 1) e.setSecondsOnFire(4);
        if (el == 2) { e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 2)); e.setTicksFrozen(e.getTicksRequiredToFreeze() + 80); }
    }
    private boolean isIce(net.minecraft.world.damagesource.DamageSource src) {
        return src.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING) || src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball
            || src.getDirectEntity() instanceof LivingEntity le && le.getMainHandItem().getItem() instanceof HyruleWeaponItem w && w.element == 2;
    }
    private boolean isHeat(net.minecraft.world.damagesource.DamageSource src) {
        return src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile pr && pr.isOnFire()
            || src.getDirectEntity() instanceof LivingEntity le && le.getMainHandItem().getItem() instanceof HyruleWeaponItem w && w.element == 1;
    }
    private void talusContact(net.minecraft.world.damagesource.DamageSource src) {
        int el = talusElement();
        if (el == 1 && isIce(src) || el == 2 && isHeat(src)) {
            cooled = 200; playSound(el == 1 ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.GLASS_BREAK, 2f, 0.6f);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.5), getZ(), 40, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.08);
        } else if (el > 0 && src.getDirectEntity() instanceof LivingEntity le && le == src.getEntity()) ignite(le, el);
    }
    /** Hides the parts called "shed*" on the client: Mucktorok's sludge shark, Stallord's torso. */
    public static final int SHED = 256;
    public boolean shed() { return (aux() & SHED) != 0; }
    private float sludge;
    private void washSludge() {
        sludge = 0; cooled = 240; setAux(aux() | SHED); playSound(SoundEvents.SLIME_SQUISH, 2f, 0.6f);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SPLASH, getX(), getY(0.5), getZ(), 80, 1, 0.8, 1, 0.2);
    }
    private void tickMucktorok() {
        if (shed()) {
            if (cooled <= 0) { setAux(aux() & ~SHED); playSound(SoundEvents.SLIME_SQUISH, 2f, 0.4f); return; }
            if (getTarget() != null && tickCount % 10 == 0 && atkKind() == null) { // helpless without it: runs
                Vec3 to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(this, 14, 5, getTarget().position());
                if (to != null) getNavigation().moveTo(to.x, to.y, to.z, 1.5);
            }
        } else if (tickCount % 2 == 0 && (isInWaterOrRain() || !level().getEntitiesOfClass(net.minecraft.world.entity.projectile.ThrownPotion.class, getBoundingBox().inflate(2.5)).isEmpty())) washSludge();
    }
    /** Second half of the fight: the skull tears loose and flies around spitting fire. */
    private void tickStallord() {
        if (phase < 1) return;
        if (!shed()) { setAux(aux() | SHED); setNoGravity(true); playSound(SoundEvents.WITHER_BREAK_BLOCK, 2f, 0.5f); }
        LivingEntity t = getTarget(); if (t == null || isDown()) return;
        Vec3 to = t.position().subtract(position()).add(0, species == Species.STALLORD ? 0 : 1.5, 0); double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        double in = atkKind() == AttackKind.CHARGE ? 0 : flat > 9 ? 0.18 : flat < 5 ? -0.1 : 0;
        setDeltaMovement(getDeltaMovement().multiply(0.8, 0.5, 0.8).add(flat < 0.1 ? 0 : (to.x * in - to.z * 0.06) / flat, Mth.clamp(to.y * 0.1, -0.25, 0.25), flat < 0.1 ? 0 : (to.z * in + to.x * 0.06) / flat));
        hurtMarked = true;
    }
    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { // long bodies reach far outside the hitbox
        return switch (species) { case DEMON_DRAGON, MORPHEEL, COLGERA, ARGOROK, GLEEOK, MOLDUGA, MOLDUKING, DARK_BEAST_GANON -> getBoundingBox().inflate(species.scale * 6); default -> super.getBoundingBoxForCulling(); };
    }
    /** Gibdo: fire or lightning turns the hide white and brittle for a few seconds; otherwise it shrugs off blows. */
    private int brittle;
    private void drop(@Nullable LivingEntity foe) {
        entityData.set(CLING, false); setNoGravity(false); setNoAi(false);
        if (foe != null) setTarget(foe);
        playSound(SoundEvents.GENERIC_BIG_FALL, 1f, 0.8f);
    }
    private void tickCling() {
        setDeltaMovement(Vec3.ZERO);
        if (tickCount % 5 != 0) return;
        if (species == Species.EVERMEAN) { // passes for a tree until someone walks up to it
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4, 1, 4), HyruleMob::isFoe)) if (canAttack(e) && hasLineOfSight(e)) { drop(e); return; }
            return;
        }
        if (!solid(level(), BlockPos.containing(getX(), getY() + getBbHeight() + 0.2, getZ()))) { drop(null); return; } // support was broken
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6, 9, 6), HyruleMob::isFoe))
            if (canAttack(e) && e.getY() < getY() + 1 && hasLineOfSight(e)) { drop(e); return; }
    }
    public HyruleBiped(EntityType<? extends HyruleBiped> t, Level l, Species s) { super(t, l); species = s; }

    public static AttributeSupplier.Builder attributes(Species s) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, s.hp).add(Attributes.ATTACK_DAMAGE, s.dmg)
                .add(Attributes.MOVEMENT_SPEED, s.speed).add(Attributes.ATTACK_KNOCKBACK, s.knock)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.FLYING_SPEED, s.speed).add(Attributes.KNOCKBACK_RESISTANCE, s.scale > 1.2 ? 0.5 : 0);
    }

    @Override protected Component getTypeName() { return species.hasRanks() ? super.getTypeName() : Component.translatable(getType().getDescriptionId()); }
    @Override public AttackKind defaultAttack() { return species.attack; }
    @Override public double reach() { return species.reach + (getMainHandItem().getItem() instanceof HyruleWeaponItem w && w.style == HyruleWeaponItem.Style.SPEAR ? 0.6 : 0); }
    @Override protected double stompChance() {
        return switch (species) { case BELL_WARDEN, KILN_CRAB, DARK_BEAST_GANON, STALLORD, EVERMEAN, GLOOM_HANDS, FLUX_CONSTRUCT, MOLDUGA, MOLDUKING, KING_BULBLIN, FYRUS, DODONGO, DARK_NUT, GUMARM, STALMASTER, KOLOKTOS, MOLDARACH, DEMISE, THE_IMPRISONED, HINOX, TALUS, GUARDIAN, STALHINOX, CALAMITY_GANON, THUNDERBLIGHT_GANON -> 0.3; case GUARDIAN_SCOUT_4 -> 0.2; case FROX -> 0.35; case CAPTAIN_CONSTRUCT -> 0.2; case MOBLIN -> 0.1; default -> 0; };
    }
    private boolean gapCloser() { return switch (species) { case LYNEL, MOBLIN, STALMOBLIN, BOSS_BOKOBLIN, HINOX, FROX, LIZALFOS, LIZALFOS_FIRE, LIZALFOS_ICE, LIZALFOS_ELEC, DARK_LIZALFOS, GIBDO, REDEAD, DARK_BEAST_GANON, PEBBLIT -> true; default -> false; }; }
    private boolean isLizalfos() { return switch (species) { case LIZALFOS, LIZALFOS_FIRE, LIZALFOS_ICE, LIZALFOS_ELEC, DARK_LIZALFOS -> true; default -> false; }; }
    private boolean isGiant() { return switch (species) { case HINOX, STALHINOX, TALUS, FROX, MOLDUGA, MOLDUKING, DODONGO, DARK_BEAST_GANON -> true; default -> false; }; }
    @Override protected boolean canCharge() {
        return switch (species) { case KILN_CRAB, LANTERN_RAY, DARK_BEAST_GANON, BLIZZETA, PEBBLIT, MALICE_BOKOBLIN, MALICE_MOBLIN, MALICE_LIZALFOS, MOLDUGA, MOLDUKING, HELMASAUR, DODONGO, SHAKOMITE, ARMOS, CURSED_BOKOBLIN, TECHNO_BOKOBLIN, BOKOBLIN, HORRIBLIN, STALKOBLIN, MOBLIN, STALMOBLIN, LYNEL, THUNDERBLIGHT_GANON, FIREBLIGHT_GANON, MASTER_KOHGA -> true; default -> false; };
    }
    // ---------------------------------------------------------------- Stal creatures: 1 HP, head pops off, body keeps fighting
    private java.util.UUID headId;
    public boolean headless() { return (aux() & 1) != 0; }
    private StalHead head() {
        return level() instanceof ServerLevel sl && headId != null && sl.getEntity(headId) instanceof StalHead h && h.isAlive() ? h : null;
    }
    private void popHead(net.minecraft.world.damagesource.DamageSource src) {
        setAux(aux() | 1);
        StalHead h = new StalHead(level(), this);
        headId = h.getUUID();
        if (src.getEntity() != null) {
            Vec3 away = h.position().subtract(src.getEntity().position()).multiply(1, 0, 1).normalize();
            h.setDeltaMovement(away.x * 0.5, 0.45, away.z * 0.5);
        }
        level().addFreshEntity(h);
        playSound(SoundEvents.SKELETON_HURT, 1f, 0.7f);
    }
    private void reattach() {
        StalHead h = head();
        if (h != null) h.discard();
        setAux(aux() & ~1); headId = null;
        playSound(SoundEvents.SKELETON_AMBIENT, 1f, 1.4f);
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.Goal() { // fetch the skull
            { setFlags(java.util.EnumSet.of(Flag.MOVE)); }
            @Override public boolean canUse() {
                StalHead h = head();
                return species != null && species.isStal() && headless() && h != null && (getTarget() == null || distanceTo(getTarget()) > 3.5);
            }
            @Override public void tick() {
                StalHead h = head();
                if (h == null) return;
                getNavigation().moveTo(h, 1.15);
                if (distanceTo(h) < 1.5) reattach();
            }
        });
    }

    private net.minecraft.server.level.ServerBossEvent bar;
    private void tickBossBar() {
        if (getMaxHealth() < 300 || !(level() instanceof ServerLevel sl)) return;
        if (bar == null) bar = new net.minecraft.server.level.ServerBossEvent(getDisplayName(), net.minecraft.world.BossEvent.BossBarColor.RED, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(Math.max(0f, getHealth() / getMaxHealth()));
        if (tickCount % 20 == 0) {
            for (var pl : sl.getPlayers(p -> p.distanceToSqr(this) < 48 * 48)) bar.addPlayer(pl);
            for (var pl : new java.util.ArrayList<>(bar.getPlayers())) if (pl.distanceToSqr(this) > 56 * 56) bar.removePlayer(pl);
        }
    }
    @Override public void remove(Entity.RemovalReason r) { if (bar != null) bar.removeAllPlayers(); super.remove(r); }
    private ItemStack altWeapon = ItemStack.EMPTY; // Yiga carry a blade AND a bow and swap by distance
    private boolean dualBow() { return species == Species.YIGA_FOOTSOLDIER || species == Species.YIGA_BLADEMASTER || species == Species.MASTER_KOHGA || species == Species.DEMON_KING_GANONDORF; }
    private void swapWeapons() { ItemStack m = getMainHandItem(); setItemSlot(EquipmentSlot.MAINHAND, altWeapon); altWeapon = m; }
    private boolean enraged;
    private int phase, phaseLock;
    /** Boss phase changes: at 50% it roars, shockwaves everyone nearby and speeds up; at 20% it goes all-out with a second burst. */
    private void enterPhase(int p) {
        phase = p; enraged = true; phaseLock = 40;
        entityData.set(ATK, -1);
        var spd = getAttribute(Attributes.MOVEMENT_SPEED); spd.setBaseValue(spd.getBaseValue() * (p == 1 ? 1.3 : 1.15));
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE); dmg.setBaseValue(dmg.getBaseValue() * (p == 1 ? 1.25 : 1.2));
        playSound(SoundEvents.ENDER_DRAGON_GROWL, 2.5f, p == 1 ? 0.8f : 0.6f);
        if (bar != null) bar.setColor(p == 1 ? net.minecraft.world.BossEvent.BossBarColor.PURPLE : net.minecraft.world.BossEvent.BossBarColor.WHITE);
        if (!(level() instanceof ServerLevel sl)) return;
        if (species == Species.DEMON_KING_GANONDORF && p == 1) for (int i = -1; i <= 1; i += 2) { // splits off phantoms
            HyruleBiped g = ModRegistry.TYPES.get(Species.PHANTOM_GANON).get().create(sl);
            if (g != null) { g.moveTo(getX() + i * 4, getY(), getZ(), getYRot(), 0); g.finalizeSpawn(sl, sl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null, null); g.setTarget(getTarget()); sl.addFreshEntity(g); }
        }
        double r = 7 + p * 2;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), HyruleMob::isFoe)) {
            e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5f);
            e.knockback(2.0, getX() - e.getX(), getZ() - e.getZ()); e.hurtMarked = true;
        }
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.5, getZ(), 1, 0, 0, 0, 0);
        sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 24, 1.2, 0.6, 1.2, 0);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.3, getZ(), 60, r * 0.4, 0.2, r * 0.4, 0.15);
    }
    @Override public boolean canStartAttack() { return phaseLock <= 0 && super.canStartAttack(); }

    @Override public void aiStep() {
        if (!level().isClientSide && isClinging()) tickCling();
        if (!level().isClientSide && level() instanceof ServerLevel fs) {
            if (cooled > 0) cooled--;
            if (brittle > 0 && brittle-- % 4 == 0) fs.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY(0.6), getZ(), 12, 0.35, 0.6, 0.35, 0.02);
            int el = tickCount % 8 == 0 ? talusElement() : 0;
            if (el > 0) fs.sendParticles(el == 1 ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE, getX(), getY(0.6), getZ(), 4, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.01);
        }
        if (species == Species.FROX && !level().isClientSide) tickVortex();
        if (species == Species.MUCKTOROK && !level().isClientSide) tickMucktorok();
        if ((species == Species.STALLORD || species == Species.STORM_ORRERY || species == Species.PAPER_REGENT) && !level().isClientSide) tickStallord();
        if (minions > 0 && tickCount % 400 == 0) minions--;
        super.aiStep();
        if (!level().isClientSide) tickBossBar();
        if (!level().isClientSide && rank() > species.maxRank()) setRank(species.maxRank());
        if (!level().isClientSide && dualBow() && !altWeapon.isEmpty() && tickCount % 10 == 0 && atkKind() == null && getTarget() != null) {
            double dd = distanceTo(getTarget()); boolean bow = getMainHandItem().getItem() instanceof HyruleBowItem;
            if (!bow && dd > 9 && altWeapon.getItem() instanceof HyruleBowItem) swapWeapons();
            else if (bow && dd < 5 && !(altWeapon.getItem() instanceof HyruleBowItem)) swapWeapons();
        }
        if (!level().isClientSide && tickCount % 5 == 0 && level() instanceof ServerLevel asl && auraParticle() != null)
            asl.sendParticles(auraParticle(), getX(), getY() + getBbHeight() * 0.6, getZ(), 2, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.01);
        if (!level().isClientSide && getMaxHealth() >= 300) {
            if (phaseLock > 0) { phaseLock--; getNavigation().stop(); }
            int want = getHealth() < getMaxHealth() * 0.2f ? 2 : getHealth() < getMaxHealth() * 0.5f ? 1 : 0;
            if (want > phase) enterPhase(want);
        }
        if (!level().isClientSide && species.isStal() && headless() && tickCount % 20 == 0 && head() == null) setAux(aux() & ~1); // head lost: grow back
    }

    // ---------------------------------------------------------------- guardians: 8 legs with own HP, beam
    public boolean isLegged() { return species == Species.GUARDIAN || species == Species.DECAYED_GUARDIAN || species == Species.CALAMITY_GANON; }
    private boolean longShooter() { if (species == Species.LIKE_LIKE) return rank() > 0; return switch (species) { case KILN_CRAB, LOOM_SHADE, LANTERN_RAY, STORM_ORRERY, PAPER_REGENT, DEMON_DRAGON, STALLORD, MUCKTOROK, BLIZZETA, MARBLED_GOHMA, COLGERA, ZANT, GANONDORF, PHANTOM_GANON, DODONGO, DIABABA, ARMOGOHMA, ARGOROK, LYNEL, HINOX, TALUS, FROX, STALHINOX, SCALDERA, THE_IMPRISONED, DEMISE, KOLOKTOS, LIZALFOS_FIRE, LIZALFOS_ICE, LIZALFOS_ELEC, MASTER_KOHGA, FIREBLIGHT_GANON, WATERBLIGHT_GANON, WINDBLIGHT_GANON, THUNDERBLIGHT_GANON -> true; default -> false; }; }
    private boolean pureBeamer() { return switch (species) { case GUARDIAN, DECAYED_GUARDIAN, GUARDIAN_TURRET, GUARDIAN_SKYWATCHER, CALAMITY_GANON, BEAMOS -> true; default -> false; }; }
    private float[] legHp;

    private Vec3 hitPoint(net.minecraft.world.damagesource.DamageSource s) {
        Entity src = s.getDirectEntity();
        if (!(src instanceof LivingEntity le)) return src.position();
        Vec3 eye = le.getEyePosition(), end = eye.add(le.getLookAngle().scale(8));
        return getBoundingBox().clip(eye, end).orElse(src.position());
    }

    /** returns true if the hit was absorbed by a leg. */
    private boolean hitLeg(net.minecraft.world.damagesource.DamageSource s, float a) {
        if (s.getDirectEntity() == null || aux() == 0xFF) return false;
        Vec3 hp = hitPoint(s);
        if ((hp.y - getY()) / getBbHeight() > 0.46) return false; // above the body line
        double yaw = Math.toRadians(yBodyRot), ox = hp.x - getX(), oz = hp.z - getZ();
        double fwd = ox * -Math.sin(yaw) + oz * Math.cos(yaw), left = ox * Math.cos(yaw) + oz * Math.sin(yaw);
        double ang = Math.atan2(-fwd, left); // model space (x = left, z = -forward)
        int best = -1; double bd = 9;
        for (int i = 0; i < 8; i++) {
            if ((aux() >> i & 1) != 0) continue;
            double df = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(ang - (i * Math.PI / 4 + Math.PI / 8))));
            if (df < bd) { bd = df; best = i; }
        }
        if (best < 0) return false;
        if (legHp == null) { legHp = new float[8]; java.util.Arrays.fill(legHp, Math.max(8, getMaxHealth() * 0.12f)); }
        legHp[best] -= a;
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1f, 0.6f);
        if (legHp[best] <= 0) {
            setAux(aux() | 1 << best);
            int alive = 8 - Integer.bitCount(aux());
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(species.speed * alive / 8.0);
            playSound(SoundEvents.ANVIL_BREAK, 1f, 0.8f);
            if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 12, .5, .3, .5, 0.02);
        }
        if (s.getEntity() instanceof LivingEntity le && HyruleMob.isFoe(le)) setTarget(le);
        return true;
    }

    private Vec3 aim, impact;
    private Vec3 beamEye() { return position().add(0, getBbHeight() * 0.58, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(0.5 * species.scale)); }

    private void line(ServerLevel sl, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions p, double step) {
        Vec3 dv = b.subtract(a); double len = dv.length(); dv = dv.normalize();
        for (double x = 0; x < len; x += step) sl.sendParticles(p, a.x + dv.x * x, a.y + dv.y * x, a.z + dv.z * x, 1, 0, 0, 0, 0);
    }

    private boolean isOriginal() { return switch (species) { case BELL_WARDEN, KILN_CRAB, LOOM_SHADE, LANTERN_RAY, STORM_ORRERY, PAPER_REGENT -> true; default -> false; }; }
    private boolean isBlight() { return switch (species) { case FIREBLIGHT_GANON, WATERBLIGHT_GANON, WINDBLIGHT_GANON, THUNDERBLIGHT_GANON -> true; default -> false; }; }
    /** element of the ground-targeted magic: 1 fire, 2 water, 3 lightning, 4 wind */
    private int areaElement() {
        return switch (species) { case DEMON_KING_GANONDORF, DEMON_DRAGON, MUCKTOROK -> 7; case BLIZZETA, LANTERN_RAY -> 5; case QUEEN_GIBDO, BELL_WARDEN -> 8; case KILN_CRAB -> 1; case STORM_ORRERY -> 3; case PAPER_REGENT -> 4; case COLGERA, MOLDUGA, MOLDUKING -> 4; case REDEAD -> 8; case ZANT -> 4; case GANONDORF -> 3; case TENTALUS -> 2; case GHIRAHIM -> 4; case DEMISE -> 3; case BLIZZROBE -> 5; case THUNDER_WIZZROBE -> 3; case WATERBLIGHT_GANON -> 2; case THUNDERBLIGHT_GANON -> 3; case WINDBLIGHT_GANON -> 4; default -> 1; };
    }
    private boolean areaUser() { return isOriginal() && species != Species.LOOM_SHADE || isBlight() || species == Species.DEMON_KING_GANONDORF || species == Species.DEMON_DRAGON || species == Species.MUCKTOROK && !shed() || species == Species.BLIZZETA || species == Species.QUEEN_GIBDO || species == Species.COLGERA || species == Species.MOLDUGA || species == Species.MOLDUKING || species == Species.ZANT || species == Species.GANONDORF || species == Species.FYRUS || species == Species.ARGOROK || species == Species.REDEAD || species == Species.TENTALUS || species == Species.GHIRAHIM || species == Species.DEMISE || species == Species.SCALDERA || species == Species.THE_IMPRISONED || species == Species.BLIZZROBE || species == Species.THUNDER_WIZZROBE || (species == Species.WIZZROBE && rank() == 3) || species == Species.CALAMITY_GANON || species == Species.MASTER_KOHGA; }

    private void fireSea(Vec3 center, int r) {
        if (!level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        BlockPos c = BlockPos.containing(center);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z > r * r + 2 || random.nextFloat() > 0.75f) continue;
            for (int y = 3; y >= -3; y--) {
                BlockPos p = c.offset(x, y, z);
                if (level().getBlockState(p).isAir() && net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState().canSurvive(level(), p)) {
                    level().setBlockAndUpdate(p, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState()); break;
                }
            }
        }
    }

    private void areaTick(ServerLevel sl, AttackKind a, int t) {
        if (aim == null) return;
        int el = areaElement();
        org.joml.Vector3f col = switch (el) { case 7 -> new org.joml.Vector3f(0.7f, 0.05f, 0.2f); case 8 -> new org.joml.Vector3f(0.7f, 0.9f, 0.7f); case 5 -> new org.joml.Vector3f(0.6f, 0.9f, 1f); case 2 -> new org.joml.Vector3f(0.2f, 0.5f, 1f); case 3 -> new org.joml.Vector3f(1f, 1f, 0.2f); case 4 -> new org.joml.Vector3f(0.6f, 1f, 0.7f); default -> new org.joml.Vector3f(1f, 0.35f, 0.05f); };
        if (t < a.hit) { // ground circle: thin while tracking, bright + pulsing once locked
            boolean locked = t > a.windup; double rad = 3.5;
            for (int i = 0; i < (locked ? 40 : 20); i++) {
                double ang = i * Math.PI * 2 / (locked ? 40 : 20) + t * 0.15;
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(col, locked ? 1.6f : 0.9f), aim.x + Math.cos(ang) * rad, aim.y + 0.1, aim.z + Math.sin(ang) * rad, 1, 0, 0, 0, 0);
            }
            if (locked && t % 4 == 0) { playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 1f, 2f); sl.sendParticles(ParticleTypes.CLOUD, aim.x, aim.y + 4, aim.z, 3, 1, 0.5, 1, 0.01); }
        }
    }

    private void areaFire(ServerLevel sl) {
        int el = areaElement(); float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        Vec3 c = aim;
        playSound(SoundEvents.GENERIC_EXPLODE, 2f, 1.3f);
        switch (el) {
            case 2 -> { // geyser: launch everything upward
                sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 160, 1.2, 2.5, 1.2, 0.3);
                sl.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 1, c.z, 60, 1.2, 2, 1.2, 0.2);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5), HyruleMob::isFoe)) {
                    e.hurt(damageSources().mobAttack(this), dmg * 0.8f); e.setDeltaMovement(e.getDeltaMovement().add(0, 1.2, 0)); e.hurtMarked = true;
                }
            }
            case 7 -> { // gloom / sludge bursts out of the ground and saps strength
                sl.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.6f, 0.03f, 0.15f), 2.5f), c.x, c.y + 0.8, c.z, 160, 1.8, 1, 1.8, 0.1);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.5, c.z, 40, 1.8, 0.6, 1.8, 0.03);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5), HyruleMob::isFoe)) {
                    e.hurt(damageSources().mobAttack(this), dmg * 0.7f);
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 140, 1)); e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                }
            }
            case 8 -> { // scream: paralyses everything near the target circle
                sl.sendParticles(ParticleTypes.NOTE, c.x, c.y + 1.5, c.z, 20, 2, 1, 2, 1);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(5), HyruleMob::isFoe)) {
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 1));
                }
            }
            case 5 -> { // blizzard: freezes everything in the circle
                sl.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1.5, c.z, 200, 2.5, 1.5, 2.5, 0.05);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5), HyruleMob::isFoe)) {
                    e.hurt(damageSources().mobAttack(this), dmg * 0.7f); e.setTicksFrozen(e.getTicksRequiredToFreeze() + 200);
                    e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                }
            }
            case 3 -> { // lightning
                net.minecraft.world.entity.LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) { bolt.moveTo(c.x, c.y, c.z); sl.addFreshEntity(bolt); }
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5), HyruleMob::isFoe)) e.hurt(damageSources().mobAttack(this), dmg * 0.8f);
            }
            case 4 -> { // whirlwind: heavy knockback outward and up
                sl.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 1, c.z, 120, 2, 1.5, 2, 0.4);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y + 1, c.z, 12, 2, 0.5, 2, 0);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(4.5), HyruleMob::isFoe)) {
                    e.hurt(damageSources().mobAttack(this), dmg * 0.6f);
                    e.knockback(2.2, c.x - e.getX(), c.z - e.getZ()); e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0)); e.hurtMarked = true;
                }
            }
            default -> { // fire pillar + sea of fire
                sl.explode(this, c.x, c.y, c.z, 2.4f, false, Level.ExplosionInteraction.MOB);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3.5), HyruleMob::isFoe)) { e.setSecondsOnFire(8); e.hurt(damageSources().mobAttack(this), dmg * 0.7f); }
                fireSea(c, 3);
                sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.5, c.z, 120, 1.5, 2.5, 1.5, 0.08);
            }
        }
    }

    @Override protected void tickAttack(AttackKind a, int t, LivingEntity tg) {
        speciesMoves(a, t, tg);
        if (a == AttackKind.AREA && level() instanceof ServerLevel asl) {
            if (t <= a.windup && tg != null) aim = Vec3.atBottomCenterOf(BlockPos.containing(tg.position())); // tracks the target's feet, then locks
            areaTick(asl, a, t);
            return;
        }
        if (a != AttackKind.BEAM || !(level() instanceof ServerLevel sl)) return;
        Vec3 eye = beamEye();
        if (t <= a.windup && tg != null) aim = tg.position().add(0, tg.getBbHeight() * 0.5, 0); // tracking
        if (aim == null) return;
        if (t < a.hit) { // laser sight: thin red while tracking, thick orange once locked
            boolean locked = t > a.windup;
            line(sl, eye, aim, new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, locked ? 0.45f : 0.05f, 0.05f), locked ? 1.6f : 1.0f), locked ? 0.2 : 0.35);
            if (t % 5 == 0) playSound(locked ? SoundEvents.NOTE_BLOCK_BIT.value() : SoundEvents.NOTE_BLOCK_HAT.value(), 1f, locked ? 2f : 1.2f);
        } else if (t <= a.hit + 8 && impact != null) { // the beam itself
            line(sl, eye, impact, ParticleTypes.END_ROD, 0.15);
            line(sl, eye, impact, new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.4f, 1f, 1f), 2.6f), 0.2);
        }
    }

    @Override protected void beamFire() {
        if (atkKind() == AttackKind.AREA) { if (level() instanceof ServerLevel asl && aim != null) areaFire(asl); return; }
        if (!(level() instanceof ServerLevel sl) || aim == null) return;
        Vec3 eye = beamEye(), dir = aim.subtract(eye).normalize();
        impact = level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(dir.scale(48)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getLocation();
        var eh = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level(), this, eye, impact, new AABB(eye, impact).inflate(1.5), e -> e instanceof LivingEntity le && HyruleMob.isFoe(le) && le.isAlive());
        if (eh != null) impact = eh.getLocation(); // the beam stops at the first enemy it meets instead of passing through
        playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 1.8f);
        sl.explode(this, impact.x, impact.y, impact.z, 3.2f, false, Level.ExplosionInteraction.MOB);
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(4.5), HyruleMob::isFoe)) {
            e.setSecondsOnFire(10); e.hurt(damageSources().mobAttack(this), dmg * 0.6f);
        }
        fireSea(impact, 4);
        sl.sendParticles(ParticleTypes.FLAME, impact.x, impact.y + 0.3, impact.z, 80, 2.5, 0.4, 2.5, 0.05);
        sl.sendParticles(ParticleTypes.LAVA, impact.x, impact.y + 0.3, impact.z, 20, 2, 0.3, 2, 0.1);
    }

    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource src, float a) {
        if ((species == Species.TALUS || species == Species.PEBBLIT) && !level().isClientSide) talusContact(src);
        if (!level().isClientSide && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (species == Species.LIKE_LIKE && rank() == 4 && cooled <= 0) { // Rock Like: the crust has to be blown off first
                if (src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) { cooled = 400; playSound(SoundEvents.STONE_BREAK, 2f, 0.6f); } else a *= 0.25f;
            }
            if (species == Species.MUCKTOROK && !shed()) { // hidden in its sludge shark: water or a heavy beating washes it off
                sludge += a; a *= 0.25f;
                if (sludge >= 60) washSludge();
            }
            if (species == Species.EVERMEAN && src.getEntity() instanceof LivingEntity le && le.getMainHandItem().is(net.minecraft.tags.ItemTags.AXES)) a *= 2;
            if (species == Species.DEMON_KING_GANONDORF && !isDown() && atkKind() == null && src.getDirectEntity() != null && random.nextFloat() < 0.25f) { // flurry-dodges like the player does
                Vec3 off = position().subtract(src.getDirectEntity().position()).multiply(1, 0, 1).normalize();
                setDeltaMovement(off.x * 0.5 - off.z * 0.5, 0.15, off.z * 0.5 + off.x * 0.5); hurtMarked = true;
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.6f); return false;
            }
        }
        if ((species == Species.GIBDO || species == Species.GIBDO_MOTH) && !level().isClientSide && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (isHeat(src) || src.is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING) || src.getDirectEntity() instanceof LivingEntity le && le.getMainHandItem().getItem() instanceof HyruleWeaponItem w && w.element == 3) brittle = 120;
            a *= brittle > 0 ? 2f : 0.5f;
        }
        if (!level().isClientSide && isClinging()) { drop(src.getEntity() instanceof LivingEntity le ? le : null); a *= 1.5f; } // arrow/parry knocks it off the ceiling
        if (phaseLock > 0 && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false; // mid-roar
        if ((species == Species.SKULLTULA || species == Species.WALL_SKULLTULA) && !level().isClientSide && src.getEntity() != null // hard back: only the front takes damage
                && getViewVector(1).dot(src.getEntity().position().subtract(position()).normalize()) < 0.2) { playSound(SoundEvents.ANVIL_LAND, 0.6f, 1.6f); return false; }
        if (species.isStal() && !level().isClientSide && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (headless()) return false;          // headless body cannot be hurt: smash the skull
            if (a > 0 && src.getEntity() != null) { popHead(src); return true; }
        }
        if (isLegged() && !level().isClientSide && hitLeg(src, a)) return true;
        boolean r = super.hurt(src, a);
        if (r && species.teleports() && !level().isClientSide && isAlive())
            for (int i = 0; i < 8; i++) if (randomTeleport(getX() + (random.nextDouble() - .5) * 16, getY() + random.nextInt(3), getZ() + (random.nextDouble() - .5) * 16, true)) break;
        return r;
    }
    @Override public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag t) { super.addAdditionalSaveData(t); if (!altWeapon.isEmpty()) t.put("Alt", altWeapon.save(new net.minecraft.nbt.CompoundTag())); t.putBoolean("Cling", isClinging()); }
    @Override public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag t) { super.readAdditionalSaveData(t); if (t.contains("Alt")) altWeapon = ItemStack.of(t.getCompound("Alt")); entityData.set(CLING, t.getBoolean("Cling")); }
    @Override protected float spinChance() { return species.spin; }

    private static boolean isBoomerang(ItemStack s) { return ForgeRegistries.ITEMS.getKey(s.getItem()).getPath().contains("boomerang"); }
    @Override protected boolean ranged() { return getMainHandItem().getItem() instanceof HyruleBowItem || species.attack == AttackKind.SHOOT || pureBeamer(); }
    @Override protected double engageRange() {
        ItemStack h = getMainHandItem();
        if (pureBeamer() || species == Species.GUARDIAN_SCOUT_4 || areaUser()) return 20;
        if (longShooter() || species == Species.DARK_BEAST_GANON) if (!(h.getItem() instanceof HyruleBowItem)) return 18;
        if (h.getItem() instanceof HyruleBowItem) return 14;
        if (isBoomerang(h)) return 9;
        double r = reach();
        if (canCharge() || gapCloser()) r = Math.max(r, 12);
        boolean oneHand = h.getItem() instanceof HyruleWeaponItem w ? w.style == HyruleWeaponItem.Style.ONE : defaultAttack() == AttackKind.SLASH;
        return oneHand ? Math.max(r, 6.5) : r;
    }

    @Override protected AttackKind chooseAttack() {
        ItemStack h = getMainHandItem(); LivingEntity t = getTarget();
        double d = t == null ? 0 : gapTo(t);
        if (areaUser() && d > 4 && d < 22 && random.nextFloat() < (species == Species.CALAMITY_GANON ? 0.03f : 0.02f) * (enraged ? 2.5f : 1f)) return AttackKind.AREA;
        if ((species == Species.LIZALFOS || species == Species.DARK_LIZALFOS || species == Species.LIZALFOS_FIRE || species == Species.LIZALFOS_ICE || species == Species.LIZALFOS_ELEC) // tail sweep
                && d <= reach() + 0.4 && getMainHandItem().isEmpty() && random.nextFloat() < 0.15f) return AttackKind.SPIN;
        if ((species == Species.HINOX || species == Species.STALHINOX) && d <= 5 && random.nextFloat() < 0.1f) return AttackKind.STOMP; // ground pound
        if (species == Species.HINOX && d <= 6 && random.nextFloat() < 0.07f) return AttackKind.LEAP; // butt slam
        if (species == Species.HINOX && d <= reach() + 0.4 && random.nextFloat() < 0.1f) return AttackKind.BITE; // headbutt
        if (species == Species.DARK_BEAST_GANON) { // breath straight ahead, trampling feet; the flanks are the safe side
            if (d > 7) return random.nextFloat() < 0.05f ? AttackKind.BEAM : d < 14 && random.nextFloat() < 0.03f ? AttackKind.CHARGE : null;
            if (random.nextFloat() < 0.08f) return AttackKind.STOMP;
        }
        if (species == Species.BELL_WARDEN && d > 3 && d < 16 && random.nextFloat() < 0.05f) return d < 8 ? AttackKind.LEAP : AttackKind.AREA; // drops its whole weight on you, or tolls from afar
        if (species == Species.MUCKTOROK && shed()) return null;
        if (species == Species.MUCKTOROK && d < 5 && random.nextFloat() < 0.06f) return AttackKind.LEAP; // belly flop
        if (species == Species.STALLORD && shed()) return d < 14 && random.nextFloat() < 0.05f ? AttackKind.SHOOT : null;
        if (species == Species.FROX && vortex <= 0 && d > 3 && d < 12) {
            float r = random.nextFloat();
            if (r < 0.015f) { vortex = 60; getNavigation().stop(); return null; } // inhale
            if (r < 0.035f) return AttackKind.LEAP; // body slam
            if (r < 0.05f) return AttackKind.CHARGE;
        }

        if ((species == Species.LIZALFOS || species == Species.LIZALFOS_FIRE || species == Species.LIZALFOS_ICE || species == Species.LIZALFOS_ELEC || species == Species.DARK_LIZALFOS)
                && d > 3 && d < 9 && random.nextFloat() < 0.04f) return AttackKind.LEAP; // lunging jump
        if ((species == Species.MOBLIN || species == Species.STALMOBLIN || species == Species.BOSS_BOKOBLIN) && d > 4 && d < 10 && random.nextFloat() < 0.03f) return AttackKind.CHARGE; // shoulder rush
        if ((species == Species.TALUS || species == Species.FROX) && d <= 5 && random.nextFloat() < 0.08f) return AttackKind.STOMP;
        if ((species == Species.GIBDO || species == Species.REDEAD) && d > 2 && d < 6 && random.nextFloat() < 0.05f) return AttackKind.LEAP; // lunge-and-grab
        if (isWizzrobe() && d < 20 && random.nextFloat() < 0.35f && level() instanceof ServerLevel sl && minions < 3) { // summon an elemental Keese
            Species ms = species == Species.BLIZZROBE ? Species.KEESE_ICE : species == Species.THUNDER_WIZZROBE ? Species.KEESE_ELEC : rank() == 1 ? Species.KEESE_ICE : rank() == 2 ? Species.KEESE_ELEC : Species.KEESE_FIRE;
            HyruleBiped m = ModRegistry.TYPES.get(ms).get().create(sl);
            if (m != null) { m.moveTo(getX() + random.nextGaussian() * 2, getY() + 1, getZ() + random.nextGaussian() * 2); m.setTarget(t); sl.addFreshEntity(m); minions++;
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, m.getX(), m.getY(), m.getZ(), 12, 0.4, 0.4, 0.4, 0.05); playSound(net.minecraft.sounds.SoundEvents.EVOKER_CAST_SPELL, 1f, 1f); }
        }
        if (species == Species.LYNEL && d > reach() + 0.4 && d < 8 && random.nextFloat() < 0.12f) return AttackKind.SLASH; // ride-by slash
        if (species == Species.LYNEL) { // gallop charge from mid range, rear-up stomp up close (BotW/TotK Lynel moves)
            if (d > 5 && d < 14 && random.nextFloat() < 0.04f * (enraged ? 2f : 1f)) return AttackKind.CHARGE;
            if (d <= 4 && random.nextFloat() < 0.12f) return AttackKind.STOMP;
        }
        if (species.attack == AttackKind.SHOOT && !(h.getItem() instanceof HyruleBowItem) && !pureBeamer()) return d <= reach() + 0.4 ? AttackKind.SHOOT : null;
        if (pureBeamer()) return d > 5 ? AttackKind.BEAM : isLegged() && random.nextFloat() < 0.4f ? AttackKind.STOMP : null;
        if (longShooter() && !(h.getItem() instanceof HyruleBowItem) && d > 6 && d < 18 && random.nextFloat() < 0.06f) return AttackKind.SHOOT;
        if (species == Species.GUARDIAN_SCOUT_4 && d > 6 && random.nextFloat() < 0.02f) return AttackKind.BEAM;
        if (h.getItem() instanceof HyruleBowItem) return d <= reach() + 0.3 ? AttackKind.SLASH : AttackKind.SHOOT;
        if (isBoomerang(h)) return d > 4 ? (random.nextFloat() < 0.6f ? AttackKind.SHOOT : null) : d <= reach() + 0.5 ? AttackKind.SLASH : null;
        return super.chooseAttack();
    }

    @Override protected boolean weakPoint(net.minecraft.world.damagesource.DamageSource src) { // Hinox: a projectile in the eye knocks it down
        var d = src.getDirectEntity();
        boolean proj = d instanceof net.minecraft.world.entity.projectile.Projectile;
        double hy = 0; boolean front = false;
        if (proj) { // a projectile still sits at last tick's position when it hits: trace its path to the hitbox
            Vec3 from = d.position(), hit = getBoundingBox().inflate(0.3).clip(from, from.add(d.getDeltaMovement().scale(1.5))).orElse(from);
            hy = (hit.y - getY()) / getBbHeight();
            front = Vec3.directionFromRotation(0, yBodyRot).dot(hit.subtract(position()).multiply(1, 0, 1).normalize()) > 0.3;
        }
        // heights follow the models: eye/face/ore position as a fraction of the hitbox
        if (species == Species.HINOX) return proj && front && hy > 0.6;
        if (species == Species.TALUS) return proj && hy > 0.74; // ore deposit on its back/top
        if (species == Species.FROX) // arrow in the eye, or a bomb going off in its mouth
            return proj && front && hy > 0.54 || src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (species == Species.GLOOM_HANDS) return src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (species == Species.COLGERA && proj && hy < 0.35) { // ringed spots underneath: fire melts the ice, then they can be shot
            if (cooled > 0) return true;
            if (isHeat(src)) { cooled = 300; playSound(SoundEvents.GLASS_BREAK, 3f, 0.7f); }
            return false;
        }
        if (species == Species.LYNEL) return proj && front && hy > 0.68 && !(getMainHandItem().getItem() instanceof HyruleBowItem); // arrow to the face; immune while aiming its own bow
        // light arrow (spectral) into the glowing flank, belly or brow
        if (species == Species.DARK_BEAST_GANON) return d instanceof net.minecraft.world.entity.projectile.SpectralArrow || proj && !front && hy > 0.3;
        if (species == Species.DEMON_DRAGON) return src.getEntity() != null && (proj ? hy > 0.75 : src.getEntity().getY() > getY(0.7)); // eyes along its back: attack from above
        if (species == Species.MORPHEEL) return proj && front && hy > 0.25 && hy < 0.75 && atkKind() != null; // the eye shows while the mouth is open
        if (species == Species.BELL_WARDEN) return proj && hy < 0.6; // the clapper hanging below the bell
        if (species == Species.KILN_CRAB) return isIce(src) || proj && !front && hy > 0.35; // chill the kiln, or shoot its door from behind
        if (species == Species.LOOM_SHADE || species == Species.PAPER_REGENT) return isHeat(src) || d instanceof Shot;
        if (species == Species.LANTERN_RAY) return proj && front && hy > 0.5; // the lantern on its lure
        if (species == Species.STORM_ORRERY) return d instanceof Shot || shed() && proj; // rally its own bolts back, or shoot the bare core
        if (species == Species.STALLORD) return shed() && proj; // knock the flying skull down
        if (species == Species.BLIZZETA) return isHeat(src);
        if (species == Species.EVERMEAN) return isHeat(src) || src.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (species == Species.LIKE_LIKE && rank() == 1) return isIce(src);
        if (species == Species.LIKE_LIKE && rank() == 4 && cooled <= 0) return false;
        // Like Like falls over, exposing its tongue, when hit with fire or lightning (IGN tips)
        return species == Species.LIKE_LIKE
            && (src.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || src.is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING)
                || src.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT)
                || d instanceof net.minecraft.world.entity.projectile.AbstractArrow a && a.isOnFire());
    }
    // ---- Frox inhale vortex: pulls you toward its mouth, swallows and chews
    private int vortex, minions;
    private boolean isWizzrobe() { return species == Species.WIZZROBE || species == Species.BLIZZROBE || species == Species.THUNDER_WIZZROBE; }
    private void tickVortex() {
        if (vortex <= 0) return;
        vortex--;
        Vec3 mouth = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.4)).add(0, getBbHeight() * 0.3, 0);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12, 3, 12), HyruleMob::isFoe)) {
            Vec3 to = mouth.subtract(e.position()); double dist = to.length(); if (dist < 0.5) continue;
            e.setDeltaMovement(e.getDeltaMovement().add(to.scale(0.07 / dist * 3))); e.hurtMarked = true;
            if (dist < 2.2 && vortex % 10 == 0) { e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5f); e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 30, 5)); }
        }
        if (level() instanceof ServerLevel sl) sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 3, 0.8, 0.5, 0.8, -0.05);
    }
    // ---- Lynel: fast, mounted-combat style combos
    @Override protected int atkSpeed() { return species == Species.LYNEL ? 2 : 1; }
    @Override protected int cooldownBase() { return species == Species.LYNEL ? 8 : phase >= 1 ? 12 : 20; }
    @Override protected AttackKind comboNext(AttackKind a, int c, LivingEntity tg) {
        if (species == Species.LYNEL && c >= 3 && random.nextFloat() < 0.3f) { slump(50); return null; } // tires out after a long combo (mountable in the games)
        if (species != Species.LYNEL || tg == null || !tg.isAlive() || c >= 4 || gapTo(tg) > reach() + 2.5) return null;
        return switch (a) {
            case SLASH -> c < 3 ? AttackKind.SLASH : AttackKind.SPIN; // slash, slash, slash, whirl
            case CHOP -> AttackKind.SLASH;
            case SMASH -> random.nextBoolean() ? AttackKind.CHOP : AttackKind.SLASH;
            case THRUST -> AttackKind.MULTI;
            case MULTI -> AttackKind.SLASH;
            default -> null;
        };
    }
    private void mountedStrafe(AttackKind a, int t, LivingEntity tg) { // ride past the target while swinging
        if (tg == null || t < 1 || t > a.hit + 2 || (a != AttackKind.SLASH && a != AttackKind.CHOP && a != AttackKind.THRUST && a != AttackKind.SMASH && a != AttackKind.MULTI)) return;
        Vec3 to = tg.position().subtract(position()).multiply(1, 0, 1); double dist = to.length(); if (dist < 0.01) return;
        Vec3 n = to.scale(1 / dist), tan = new Vec3(-n.z, 0, n.x).scale(combo() % 2 == 0 ? 1 : -1);
        double fwd = dist > reach() * 0.7 ? 0.22 : -0.04;
        Vec3 v = n.scale(fwd).add(tan.scale(0.26));
        setDeltaMovement(v.x, getDeltaMovement().y, v.z); hurtMarked = true;
    }

    /** Wind-up cues so the player can read the move: red eyes on a diving Keese, pawing hooves before a Lynel charge, a red warning ring for area slams. */
    private void telegraph(ServerLevel sl, AttackKind a, int t) {
        var red = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.1f, 0.1f), 1.2f);
        if (t > a.windup) return;
        if (a == AttackKind.BITE && (species == Species.KEESE || species == Species.KEESE_FIRE || species == Species.KEESE_ICE || species == Species.KEESE_ELEC || species == Species.KEESE_DARK) && t % 2 == 0) {
            Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(0.3);
            sl.sendParticles(red, getX() + f.x, getY() + getBbHeight() * 0.65, getZ() + f.z, 2, 0.12, 0.05, 0.12, 0);
        }
        if (species == Species.LYNEL && a == AttackKind.CHARGE && t % 3 == 0) { // paw the ground
            Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(1.2);
            var bs = level().getBlockState(BlockPos.containing(getX() + f.x, getY() - 0.5, getZ() + f.z));
            if (!bs.isAir()) sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, bs), getX() + f.x, getY() + 0.1, getZ() + f.z, 6, 0.3, 0.05, 0.3, 0.05);
            playSound(SoundEvents.HORSE_STEP, 1f, 0.6f);
        }
        if ((a == AttackKind.STOMP || a == AttackKind.LEAP) && (isGiant() || species == Species.LYNEL) && t % 4 == 0) { // area warning ring
            double rad = a == AttackKind.STOMP ? 5.5 : 4.5;
            for (int i = 0; i < 24; i++) { double ang = i * Math.PI / 12; sl.sendParticles(red, getX() + Math.cos(ang) * rad, getY() + 0.15, getZ() + Math.sin(ang) * rad, 1, 0, 0, 0, 0); }
        }
    }

    /** Per-species hit behaviour layered on the generic attack kinds. */
    private void speciesMoves(AttackKind a, int t, LivingEntity tg) {
        if (!(level() instanceof ServerLevel sl)) return;
        if (t == 1 && (a == AttackKind.CHARGE || a == AttackKind.STOMP || a == AttackKind.LEAP) && (species == Species.LYNEL || isGiant() || isLizalfos() || species == Species.MOBLIN || species == Species.BOSS_BOKOBLIN)) { // telegraph: roar + angry puff
            playSound(net.minecraft.sounds.SoundEvents.RAVAGER_ROAR, 1.2f, Math.max(0.5f, 1.6f - getBbHeight() * 0.15f));
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight() * 0.9, getZ(), 4, 0.3, 0.2, 0.3, 0);
        }
        telegraph(sl, a, t);
        if (species == Species.LYNEL) mountedStrafe(a, t, tg);
        if (species == Species.LYNEL && a == AttackKind.CHARGE && t >= a.windup && t < a.windup + 20) { // trample everything on the path
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.6), HyruleMob::isFoe)) if (e.invulnerableTime <= 0) {
                e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6f);
                e.knockback(1.0, getX() - e.getX(), getZ() - e.getZ()); e.hurtMarked = true;
            }
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 3, 0.4, 0.05, 0.4, 0.02);
        }
        if (a.hitsAt(t) && a == AttackKind.STOMP && isGiant()) { // expanding shockwave ring
            for (int ring = 1; ring <= 4; ring++) for (int i = 0; i < 16; i++) {
                double ang = i * Math.PI / 8, r = ring * 1.2;
                var bs = sl.getBlockState(BlockPos.containing(getX() + Math.cos(ang) * r, getY() - 0.5, getZ() + Math.sin(ang) * r));
                if (!bs.isAir()) sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, bs), getX() + Math.cos(ang) * r, getY() + 0.2, getZ() + Math.sin(ang) * r, 2, 0.1, 0.1, 0.1, 0.05);
            }
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.5, 1.5, 5.5), HyruleMob::isFoe)) if (e.onGround()) { e.setDeltaMovement(e.getDeltaMovement().add(0, 0.6, 0)); e.hurtMarked = true; }
        }
        if (a.hitsAt(t) && a == AttackKind.LEAP && (isGiant() || species == Species.LYNEL)) { // body slam / jump smash: wide shockwave
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.5, 1.5, 4.5), HyruleMob::isFoe)) {
                e.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.7f);
                e.knockback(1.0, getX() - e.getX(), getZ() - e.getZ()); e.hurtMarked = true;
            }
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, getX(), getY() + 0.2, getZ(), 2, 1.5, 0.1, 1.5, 0);
        }
        if (a.hitsAt(t) && tg != null && gapTo(tg) < reach() + 2.2) {
            if (species == Species.LIKE_LIKE && a == AttackKind.BITE) { // swallow: drag in, hold, lock the shield
                Vec3 in = position().subtract(tg.position()).multiply(1, 0, 1).normalize().scale(0.6);
                tg.setDeltaMovement(in.x, 0.1, in.z); tg.hurtMarked = true;
                tg.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 6));
                if (tg instanceof net.minecraft.world.entity.player.Player pl) pl.getCooldowns().addCooldown(net.minecraft.world.item.Items.SHIELD, 100);
            }
            if ((species == Species.HINOX || species == Species.STALHINOX) && a == AttackKind.SMASH && random.nextFloat() < 0.25f) { // grab and hurl
                Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(1.6);
                tg.setDeltaMovement(f.x, 0.9, f.z); tg.hurtMarked = true;
                playSound(net.minecraft.sounds.SoundEvents.RAVAGER_ATTACK, 1.2f, 0.6f);
            }
            if ((species == Species.MOBLIN || species == Species.STALMOBLIN || species == Species.BOSS_BOKOBLIN) && a == AttackKind.CHARGE) // rush slams you off your feet
                tg.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            if ((species == Species.GIBDO || species == Species.REDEAD) && a == AttackKind.LEAP || species == Species.GLOOM_HANDS && random.nextFloat() < 0.4f) { // grab: held in place and drained
                tg.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 50, 4));
                tg.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 80, 0));
            }
            if (isLizalfos() && a == AttackKind.LEAP) { tg.setDeltaMovement(tg.getDeltaMovement().add(0, 0.4, 0)); tg.hurtMarked = true; } // tail flick launches you
        }
    }

    @Override protected void shoot(LivingEntity t) {
        ItemStack h = getMainHandItem();
        double dx = t.getX() - getX(), dy = t.getY(0.33) - getEyeY(), dz = t.getZ() - getZ();
        double h2 = Math.sqrt(dx * dx + dz * dz);
        float dmg = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (h.getItem() instanceof HyruleBowItem b) {
            net.minecraft.world.entity.projectile.Arrow a = new net.minecraft.world.entity.projectile.Arrow(level(), this);
            a.setBaseDamage(b.dmg * 0.4 + dmg * 0.3);
            a.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
            a.shoot(dx, dy + h2 * 0.2, dz, 1.6f, 3f);
            level().addFreshEntity(a);
            if (isBlight() || species == Species.MASTER_KOHGA || species == Species.YIGA_BLADEMASTER || species == Species.LYNEL) // boss volley: 2 extra arrows fanned out
                for (int i = -1; i <= 1; i += 2) {
                    net.minecraft.world.entity.projectile.Arrow x = new net.minecraft.world.entity.projectile.Arrow(level(), this);
                    x.setBaseDamage(b.dmg * 0.4 + dmg * 0.3); x.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
                    double ang = i * 0.18, cs = Math.cos(ang), sn = Math.sin(ang);
                    x.shoot(dx * cs - dz * sn, dy + h2 * 0.2, dx * sn + dz * cs, 1.6f, 3f);
                    level().addFreshEntity(x);
                }
        } else {
            boolean boom = isBoomerang(h);
            int ty = boom ? 4 : species == Species.LIKE_LIKE ? rank() % 4 : species == Species.STORM_ORRERY ? 3 : species == Species.KILN_CRAB || species == Species.DEMON_DRAGON || species == Species.STALLORD ? 1 : species == Species.LANTERN_RAY || species == Species.BLIZZETA || species == Species.MUCKTOROK ? 2 : species == Species.FIREBLIGHT_GANON || species == Species.MASTER_KOHGA || species == Species.LIZALFOS_FIRE || species == Species.DODONGO || species == Species.ARGOROK || species == Species.POE || species == Species.SCALDERA || species == Species.THE_IMPRISONED || species == Species.FROG_MAGMA ? 1 : species == Species.FROG_WATER ? 2 : species == Species.PARASPALAS || species == Species.FROG_ELEC || species == Species.FROG_DARK ? 3 : species == Species.MARBLED_GOHMA || species == Species.COLGERA || species == Species.DEMISE || species == Species.ZANT || species == Species.GANONDORF || species == Species.ARMOGOHMA ? 3 : species == Species.DIABABA ? 0 : species == Species.KOLOKTOS ? 0 : species == Species.LIZALFOS_ICE || species == Species.BLIZZROBE ? 2 : species == Species.THUNDER_WIZZROBE ? 3 : species == Species.LIZALFOS_ELEC ? 3 : species == Species.WATERBLIGHT_GANON ? 2 : species == Species.WINDBLIGHT_GANON || species == Species.THUNDERBLIGHT_GANON ? 3 : species == Species.OCTOROK || species == Species.HINOX || species == Species.STALHINOX || species == Species.TALUS || species == Species.FROX ? 0 :  new int[]{1, 2, 3, 1, 3}[rank()];
            Shot s = new Shot(level(), this, ty, boom ? h.copy() : new ItemStack(ModRegistry.shotItem(ty)), dmg);
            s.shoot(dx, dy + h2 * (ty == 0 ? 0.05 : 0), dz, boom ? 1.1f : 1.2f, 1f);
            level().addFreshEntity(s);
            if (species == Species.LOOM_SHADE || species == Species.PAPER_REGENT || species == Species.STORM_ORRERY && enraged) // fan of needles / paper blades / sparks, wider once enraged
                for (int n = enraged ? 2 : 1, i = -n; i <= n; i++) {
                    if (i == 0) continue;
                    Shot x = new Shot(level(), this, ty, new ItemStack(ModRegistry.shotItem(ty)), dmg * 0.6f);
                    double cs = Math.cos(i * 0.2), sn = Math.sin(i * 0.2);
                    x.shoot(dx * cs - dz * sn, dy + h2 * (ty == 0 ? 0.05 : 0), dx * sn + dz * cs, 1.2f, 1f); level().addFreshEntity(x);
                }
            if (species == Species.TALUS) for (int i = -1; i <= 1; i += 2) { // detaches and hurls its arms in succession
                Shot x = new Shot(level(), this, ty, new ItemStack(ModRegistry.shotItem(ty)), dmg);
                double ang = i * 0.22, cs = Math.cos(ang), sn = Math.sin(ang);
                x.shoot(dx * cs - dz * sn, dy + h2 * 0.05, dx * sn + dz * cs, 1.0f, 1f); level().addFreshEntity(x);
            }
        }
        playSound(net.minecraft.sounds.SoundEvents.ARROW_SHOOT, 1f, 0.8f + random.nextFloat() * 0.4f);
    }

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor lv, DifficultyInstance d, MobSpawnType r,
                                                  @Nullable SpawnGroupData g, @Nullable net.minecraft.nbt.CompoundTag tag) {
        g = super.finalizeSpawn(lv, d, r, g, tag);
        int roll = random.nextInt(100), rank = 0;
        for (int i = 0; i < 5 && roll >= RANK_WEIGHT[i]; i++) { roll -= RANK_WEIGHT[i]; rank = i + 1; }
        if (species.elemental()) rank = random.nextInt(species.maxRank() + 1);
        setRank(Math.min(rankFixed ? rank() : rank, species.maxRank()));
        boolean king = species == Species.GLEEOK && rank() == 3;
        int tier = species.elemental() ? king ? 1 : 0 : rank();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(species.isStal() ? 1 : species.hp * Species.HP_MUL[tier]);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(species.dmg * Species.DMG_MUL[tier]);
        setHealth(getMaxHealth());
        populateDefaultEquipmentSlots(lv.getRandom(), d);
        if (getBbHeight() >= 5) playSound(SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.7f); // arrival roar
        if ((species == Species.HORRIBLIN || species == Species.CHUCHU) && r != MobSpawnType.SPAWN_EGG && random.nextFloat() < 0.5f) cling(lv);
        if (species == Species.EVERMEAN && r != MobSpawnType.SPAWN_EGG) { entityData.set(CLING, true); setNoAi(true); }
        return g;
    }

    @Override protected void populateDefaultEquipmentSlots(RandomSource r, DifficultyInstance d) {
        String[] pool = species.weapons[rank()];
        if (pool.length == 0) return;
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HyruleCreatures.ID, pool[r.nextInt(pool.length)]));
        ItemStack s = new ItemStack(item);
        s.setDamageValue(r.nextInt(Math.max(1, s.getMaxDamage() / 2)));
        if (dualBow()) { // sword in hand, bow on the back
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HyruleCreatures.ID, species == Species.DEMON_KING_GANONDORF ? "ganon_sword" : "yiga_blade"))));
            altWeapon = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HyruleCreatures.ID, new String[]{"yiga_bow", "soldiers_bow", "knights_bow", "royal_bow", "royal_bow"}[rank()])));
            if (species == Species.MASTER_KOHGA || species == Species.DEMON_KING_GANONDORF) altWeapon = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HyruleCreatures.ID, "royal_bow")));
            setDropChance(EquipmentSlot.MAINHAND, 0.2f); return;
        }
        setItemSlot(EquipmentSlot.MAINHAND, s);
        setDropChance(EquipmentSlot.MAINHAND, 0.2f);
        String[] sh = SHIELDS.get(species);
        if (sh == null) sh = SHIELDS2.get(species);
        if (sh != null && !(s.getItem() instanceof HyruleBowItem) && !(s.getItem() instanceof HyruleWeaponItem w && w.style != HyruleWeaponItem.Style.ONE) && r.nextFloat() < 0.65f) {
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HyruleCreatures.ID, sh[rank()]))));
            setDropChance(EquipmentSlot.OFFHAND, 0.15f);
        }
    }

    // ---------------------------------------------------------------- sounds & particles
    /** Giants shake the ground with each step. */
    @Override protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState st) {
        super.playStepSound(pos, st);
        if (isGiant() || species == Species.LYNEL) playSound(SoundEvents.IRON_GOLEM_STEP, 0.9f, 0.6f);
    }
    private int soundGroup() { // 0 piglin-like, 1 lizard, 2 bat, 3 skeleton, 4 golem, 5 spirit, 6 slime, 7 zombie, 8 beast
        return switch (species) {
            case BOKOBLIN, MOBLIN, HORRIBLIN, TECHNO_BOKOBLIN, CURSED_BOKOBLIN, BULBLIN, KING_BULBLIN, QUADRO_BABA -> 0;
            case LIZALFOS, LIZALFOS_FIRE, LIZALFOS_ICE, LIZALFOS_ELEC, DARK_LIZALFOS, DINOLFOS, AERALFOS, SKULLTULA, WALL_SKULLTULA, TEKTITE, SHAKOMITE, PETIT_MOLDORM, MOLDARACH -> 1;
            case AEROCUDA, KEESE, KEESE_FIRE, KEESE_ICE, KEESE_ELEC, KEESE_DARK, KARGAROK, PEAHAT, GLEEOK, ARGOROK -> 2;
            case STALKOBLIN, STALMOBLIN, STALIZALFOS, STALHINOX, STALFOS, STALMASTER, DEATH_SWORD, STALHOUND, STALHORSE, STALLORD -> 3;
            case BELL_WARDEN, STORM_ORRERY, PEBBLIT, TALUS, FROX, HINOX, ARMOS, BEAMOS, GUARDIAN, DECAYED_GUARDIAN, GUARDIAN_TURRET, GUARDIAN_SKYWATCHER, GUARDIAN_SCOUT_1, GUARDIAN_SCOUT_2, GUARDIAN_SCOUT_3, GUARDIAN_SCOUT_4,
                 SOLDIER_CONSTRUCT, CAPTAIN_CONSTRUCT, KOLOKTOS, DARK_NUT, CALAMITY_GANON, SCALDERA, GUMARM, THE_IMPRISONED, TENTALUS, ARMOGOHMA, PARASPALAS -> 4;
            case LOOM_SHADE, PAPER_REGENT, MALICE_BOKOBLIN, MALICE_MOBLIN, MALICE_LIZALFOS, BLIZZETA, WIZZROBE, BLIZZROBE, THUNDER_WIZZROBE, GHIRAHIM, ZANT, POE, BUBBLE_FIRE, BUBBLE_ICE, BUBBLE_DARK, PHANTOM_GANON, FIREBLIGHT_GANON, WATERBLIGHT_GANON, WINDBLIGHT_GANON, THUNDERBLIGHT_GANON -> 5;
            case CHUCHU, MUCKTOROK -> 6;
            case GIBDO, GIBDO_MOTH, REDEAD, YIGA_FOOTSOLDIER, YIGA_BLADEMASTER, MASTER_KOHGA -> 7;
            default -> 8;
        };
    }
    @Override public float getVoicePitch() { return Math.max(0.5f, Math.min(1.2f, 1.3f - species.scale * 0.1f)) + (random.nextFloat() - random.nextFloat()) * 0.05f; } // bigger = deeper
    @Override protected SoundEvent getAmbientSound() {
        return switch (soundGroup()) { case 0 -> SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT; case 1 -> SoundEvents.ENDERMITE_AMBIENT; case 2 -> SoundEvents.BAT_AMBIENT; case 3 -> SoundEvents.SKELETON_AMBIENT;
            case 4 -> null; case 5 -> SoundEvents.VEX_AMBIENT; case 6 -> SoundEvents.SLIME_SQUISH_SMALL; case 7 -> SoundEvents.ZOMBIE_AMBIENT; default -> SoundEvents.RAVAGER_AMBIENT; };
    }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) {
        return switch (soundGroup()) { case 0 -> SoundEvents.ZOMBIFIED_PIGLIN_HURT; case 1 -> SoundEvents.ENDERMITE_HURT; case 2 -> SoundEvents.BAT_HURT; case 3 -> SoundEvents.SKELETON_HURT;
            case 4 -> SoundEvents.IRON_GOLEM_HURT; case 5 -> SoundEvents.VEX_HURT; case 6 -> SoundEvents.SLIME_HURT_SMALL; case 7 -> SoundEvents.ZOMBIE_HURT; default -> SoundEvents.RAVAGER_HURT; };
    }
    @Override protected SoundEvent getDeathSound() {
        return switch (soundGroup()) { case 0 -> SoundEvents.ZOMBIFIED_PIGLIN_DEATH; case 1 -> SoundEvents.ENDERMITE_DEATH; case 2 -> SoundEvents.BAT_DEATH; case 3 -> SoundEvents.SKELETON_DEATH;
            case 4 -> SoundEvents.IRON_GOLEM_DEATH; case 5 -> SoundEvents.VEX_DEATH; case 6 -> SoundEvents.SLIME_DEATH_SMALL; case 7 -> SoundEvents.ZOMBIE_DEATH; default -> SoundEvents.RAVAGER_DEATH; };
    }
    private net.minecraft.core.particles.ParticleOptions deathParticle() {
        return switch (soundGroup()) {
            case 3 -> new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BONE_BLOCK.defaultBlockState());
            case 4 -> new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, (species == Species.TALUS || species == Species.FROX || species == Species.SCALDERA || species == Species.THE_IMPRISONED
                    ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.IRON_BLOCK).defaultBlockState());
            case 5 -> ParticleTypes.SOUL; case 6 -> ParticleTypes.ITEM_SLIME; default -> ParticleTypes.POOF;
        };
    }
    private net.minecraft.core.particles.ParticleOptions auraParticle() {
        return switch (species) {
            case KILN_CRAB, FIREBLIGHT_GANON, SCALDERA, GUMARM, BUBBLE_FIRE, LIZALFOS_FIRE, KEESE_FIRE, FYRUS, DEMISE -> ParticleTypes.FLAME;
            case WATERBLIGHT_GANON, TENTALUS -> ParticleTypes.DRIPPING_WATER;
            case STORM_ORRERY, THUNDERBLIGHT_GANON, ZANT, THUNDER_WIZZROBE, KEESE_ELEC, LIZALFOS_ELEC, TECHNO_BOKOBLIN -> ParticleTypes.ELECTRIC_SPARK;
            case WINDBLIGHT_GANON -> ParticleTypes.CLOUD;
            case LANTERN_RAY, BLIZZETA, BLIZZROBE, BUBBLE_ICE, KEESE_ICE, LIZALFOS_ICE -> ParticleTypes.SNOWFLAKE;
            case DARK_BEAST_GANON, DEMON_KING_GANONDORF, DEMON_DRAGON, MALICE_BOKOBLIN, MALICE_MOBLIN, MALICE_LIZALFOS, CALAMITY_GANON, SHADOW_BEAST, HORRIBLIN, CURSED_BOKOBLIN, BUBBLE_DARK, KEESE_DARK -> ParticleTypes.SMOKE;
            case POE, GHIRAHIM -> ParticleTypes.SOUL_FIRE_FLAME;
            default -> null;
        };
    }

    @Override public void die(net.minecraft.world.damagesource.DamageSource src) {
        super.die(src);
        if (!level().isClientSide && level() instanceof ServerLevel dsl)
            dsl.sendParticles(deathParticle(), getX(), getY() + getBbHeight() * 0.5, getZ(), 25 + (int) (getBbHeight() * 8), getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.05);
        if (!level().isClientSide && head() != null) head().discard();
        if ((species == Species.GLOOM_HANDS || species == Species.DEMON_KING_GANONDORF) && level() instanceof ServerLevel gl) { // the hands call Phantom Ganon; the Demon King swallows his stone and becomes a dragon
            HyruleBiped pg = ModRegistry.TYPES.get(species == Species.GLOOM_HANDS ? Species.PHANTOM_GANON : Species.DEMON_DRAGON).get().create(gl);
            if (pg != null) { pg.moveTo(getX(), getY() + (species == Species.GLOOM_HANDS ? 0 : 6), getZ(), getYRot(), 0); pg.finalizeSpawn(gl, gl.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null, null); pg.setTarget(getTarget()); gl.addFreshEntity(pg); }
        }
        if (!level().isClientSide && species == Species.CHUCHU && !isMini())
            for (int i = 0; i < 2; i++) {
                HyruleBiped m = ModRegistry.TYPES.get(Species.CHUCHU).get().create(level());
                m.moveTo(getX() + (i * 2 - 1) * 0.4, getY(), getZ(), random.nextFloat() * 360, 0);
                m.setRank(rank()); m.setMini(true);
                m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(4); m.setHealth(4);
                m.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(species.dmg * 0.5);
                level().addFreshEntity(m);
            }
    }

    @Override public boolean doHurtTarget(Entity t) {
        boolean ok = super.doHurtTarget(t);
        if (ok && t instanceof LivingEntity e) {
            int el = switch (species) { case LIKE_LIKE -> rank() % 4 == 0 ? 7 : rank(); case PEBBLIT -> talusElement(); case BLIZZETA -> 2; case DEMON_KING_GANONDORF, DEMON_DRAGON, DARK_BEAST_GANON, MUCKTOROK, MALICE_BOKOBLIN, MALICE_MOBLIN, MALICE_LIZALFOS, GLOOM_HANDS, SEIZED_CONSTRUCT -> 7; case BUBBLE_FIRE -> 1; case BUBBLE_ICE -> 2; case BUBBLE_DARK -> 7; case REDEAD -> 9; case DARK_LIZALFOS, KEESE_DARK -> 7; case TECHNO_BOKOBLIN, SHAKOMITE -> 3; case MOLDARACH -> 6; case KEESE_FIRE -> 1; case KEESE_ICE -> 2; case KEESE_ELEC -> 3; case CHUCHU -> rank(); case TALUS -> talusElement(); default -> 0; };
            if (species == Species.AEROCUDA) { e.setDeltaMovement(e.getDeltaMovement().add(0, 0.55, 0)); e.hurtMarked = true; } // snatches and drops its prey
            switch (el) {
                case 1 -> e.setSecondsOnFire(4);
                case 2 -> { e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 100, 2)); e.setTicksFrozen(e.getTicksRequiredToFreeze() + 80); }
                case 3 -> e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 1));
                case 6 -> e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 120, 1));
                case 9 -> e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                case 7 -> { e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 140, 2)); e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN, 140, 2)); }
                default -> {}
            }
        }
        return ok;
    }

    @Override public boolean causeFallDamage(float f, float m, net.minecraft.world.damagesource.DamageSource s) {
        return !species.flies && super.causeFallDamage(f, m, s);
    }
}
