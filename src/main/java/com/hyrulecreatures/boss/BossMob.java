package com.hyrulecreatures.boss;

import com.hyrulecreatures.*;
import java.util.*;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

/** Server side of the six original bosses: a move list per species, phases, and big-creature locomotion. */
public class BossMob extends HyruleBiped {
    /** sequence number << 8 | code: 0 idle, 1 intro, 2 phase change, 3 + ordinal of a Move. The client runs its own clock from the moment this changes. */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(BossMob.class, EntityDataSerializers.INT);
    public static final int INTRO = 1, PHASE = 2, FIRST = 3, INTRO_TIME = 70, PHASE_TIME = 70, DEATH_TIME = 90;
    public static final double RING_SPEED = 0.5, RING_MAX = 20;

    /** client-side animation state (client.boss.BossAnim); typed as Object so that a dedicated server never loads it */
    public Object anim;
    /** dev tools: no moves of its own */
    public boolean puppet;
    private int t, gap = 25;
    private final Map<Move, Integer> ready = new EnumMap<>(Move.class);
    private final Map<Integer, Integer> struck = new HashMap<>();
    private Vec3 mark = Vec3.ZERO, dir = Vec3.ZERO;
    private float faceYaw; private Move last;

    public BossMob(EntityType<? extends HyruleBiped> type, Level l, Species s) {
        super(type, l, s);
        moveControl = new Stride(this);
        setMaxUpStep(1.6f); xpReward = 250;
        if (s.flies) setNoGravity(true);
    }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(MOVE, 0); }
    public int seq() { return entityData.get(MOVE); }
    public int code() { return entityData.get(MOVE) & 255; }
    @Nullable public Move move() { int c = code(); return c < FIRST ? null : Move.values()[c - FIRST]; }
    public int phaseNow() { return aux() & 3; }
    public boolean flying() { return species.flies || species == Species.PAPER_REGENT && phaseNow() > 0; }

    /** dev tools: start a move or state by hand */
    public void begin(int code) { t = 0; struck.clear(); entityData.set(MOVE, ((seq() >> 8) + 1 & 0x7FFFFF) << 8 | code); }
    public void play(Move m) { begin(FIRST + m.ordinal()); last = m; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Fight());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.002f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, HyruleMob.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, HyruleMob::isFoe));
    }
    @Override protected BodyRotationControl createBodyControl() { // the body always follows yRot, which the server turns at the pace of a heavy creature
        return new BodyRotationControl(this) { @Override public void clientTick() { yBodyRot = Mth.rotLerp(0.5f, yBodyRot, getYRot()); yHeadRot = yBodyRot; } };
    }
    @Override protected boolean staggers() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override public boolean canBeAffected(MobEffectInstance e) { return e.getEffect().isBeneficial(); }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(flying() ? 12 : 8); }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor lv, DifficultyInstance d, MobSpawnType r, @Nullable SpawnGroupData g, @Nullable CompoundTag tag) {
        g = super.finalizeSpawn(lv, d, r, g, tag); intro(); return g;
    }
    public void intro() {
        begin(INTRO); phaseLock = INTRO_TIME;
        if (level() instanceof ServerLevel sl) for (ServerPlayer p : sl.getPlayers(q -> q.distanceToSqr(this) < 48 * 48)) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(12, 60, 24));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("boss.hyrulecreatures." + species.id + ".epithet").withStyle(net.minecraft.ChatFormatting.GRAY)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("boss.hyrulecreatures." + species.id + ".name").withStyle(net.minecraft.ChatFormatting.GOLD)));
        }
    }

    // ---------------------------------------------------------------- phases, wounds, death
    @Override protected void enterPhase(int p) {
        phase = p; setAux(p | SHED); gap = 0;
        var spd = getAttribute(Attributes.MOVEMENT_SPEED); spd.setBaseValue(species.speed * (p == 1 ? 1.25 : 1.4));
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE); dmg.setBaseValue(species.dmg * (p == 1 ? 1.15 : 1.3));
        if (bar != null) bar.setColor(p == 1 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.WHITE);
        if (p == 1) { slump(0); begin(PHASE); phaseLock = PHASE_TIME; if (flying()) setNoGravity(true); }
        playSound(BossSounds.voice(species), 3f, p == 1 ? 0.85f : 0.7f);
    }
    @Override protected boolean weakPoint(DamageSource src) {
        Entity d = src.getDirectEntity(); double[] at = shotAt(d); boolean arrow = d instanceof net.minecraft.world.entity.projectile.Projectile, own = d instanceof Shot sh && sh.type() == (species == Species.STORM_ORRERY ? 3 : species == Species.LOOM_SHADE ? 5 : 6);
        return switch (species) {
            case BELL_WARDEN -> arrow && at[0] > 0.15 && at[0] < 0.5;            // the ghost light swinging below the bell
            case KILN_CRAB -> isIce(src) || arrow && at[1] < -0.3 && at[0] > 0.4; // chill the kiln, or shoot its door from behind
            case LOOM_SHADE, PAPER_REGENT -> isHeat(src) || own;                  // thread and paper burn; their own blades bite back
            case LANTERN_RAY -> arrow && at[1] > 0.3 && at[0] > 0.6;              // the great lantern on its lure
            case STORM_ORRERY -> own || arrow && (phaseNow() > 0 || move() == Move.BEAMS && t > 28 && t < 110); // rally its bolts, or shoot the bare core
            default -> false;
        };
    }
    @Override public boolean hurt(DamageSource s, float a) {
        if (species == Species.KILN_CRAB && s.is(DamageTypeTags.IS_FIRE)) return false;
        if (species == Species.STORM_ORRERY && s.is(DamageTypeTags.IS_LIGHTNING)) return false;
        if (s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || s.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING)) return false;
        boolean was = isDown(), r = super.hurt(s, a);
        if (!level().isClientSide && !was && isDown()) { begin(0); gap = 10; playSound(BossSounds.FALL.get(), 3f, 1f); if (flying()) setNoGravity(false); }
        return r;
    }
    @Override public void die(DamageSource s) { super.die(s); if (!level().isClientSide) { begin(0); setNoGravity(false); playSound(BossSounds.voice(species), 4f, 0.55f); } }
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel sl)) return;
        if (deathTime == 44) { playSound(BossSounds.FALL.get(), 4f, 0.8f); sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.4, getZ(), 40, getBbWidth() * 0.8, 0.3, getBbWidth() * 0.8, 0.02); }
        if (deathTime > 50 && deathTime % 3 == 0) sl.sendParticles(soul(), getX(), getY() + 1.2, getZ(), 14, getBbWidth() * 0.6, 0.8, getBbWidth() * 0.6, 0.06);
        if (deathTime >= DEATH_TIME && !isRemoved()) {
            sl.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.5, getZ(), 2, 0, 0, 0, 0); sl.sendParticles(soul(), getX(), getY() + 1.5, getZ(), 160, 1.4, 1.2, 1.4, 0.28);
            playSound(BossSounds.voice(species), 3f, 1.4f); level().broadcastEntityEvent(this, (byte) 60); remove(RemovalReason.KILLED);
        }
    }
    private ParticleOptions soul() { return switch (species) { case BELL_WARDEN -> ParticleTypes.SOUL_FIRE_FLAME; case KILN_CRAB -> ParticleTypes.FLAME; case LANTERN_RAY -> ParticleTypes.SNOWFLAKE; case STORM_ORRERY -> ParticleTypes.ELECTRIC_SPARK; default -> ParticleTypes.END_ROD; }; }
    @Override protected SoundEvent getDeathSound() { return BossSounds.voice(species); }
    @Override protected SoundEvent getAmbientSound() { return random.nextInt(3) == 0 && getTarget() == null ? BossSounds.voice(species) : null; }
    @Override protected void playStepSound(BlockPos p, net.minecraft.world.level.block.state.BlockState st) {} // the client plays a step when a foot is planted
    @Override public void addAdditionalSaveData(CompoundTag n) { super.addAdditionalSaveData(n); n.putInt("BossPhase", phase); }
    @Override public void readAdditionalSaveData(CompoundTag n) { super.readAdditionalSaveData(n); phase = n.getInt("BossPhase"); if (phase > 0) { setAux(phase | SHED); if (flying()) setNoGravity(true); } }

    // ---------------------------------------------------------------- locomotion
    /** Walks towards the wanted position without turning first, so heavy bodies can circle and back off while facing their prey. */
    private static class Stride extends MoveControl {
        Stride(Mob m) { super(m); }
        @Override public void tick() {
            if (operation != Operation.MOVE_TO) return;
            operation = Operation.WAIT;
            double dx = wantedX - mob.getX(), dz = wantedZ - mob.getZ(), d = Math.sqrt(dx * dx + dz * dz), v = speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
            if (d < 0.05) return;
            Vec3 m = mob.getDeltaMovement(); double k = Math.min(1, d) * v / d;
            mob.setDeltaMovement(m.x + (dx * k - m.x) * 0.35, m.y, m.z + (dz * k - m.z) * 0.35);
            if (wantedY - mob.getY() > mob.getStepHeight() && mob.horizontalCollision) mob.getJumpControl().jump();
        }
    }
    private void turn(@Nullable Vec3 at, float max) {
        if (at == null) return;
        double dx = at.x - getX(), dz = at.z - getZ(); if (dx * dx + dz * dz < 0.2) return;
        setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(dz, dx)) - 90, max));
    }
    private double floorBelow() { return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ()); }
    /** drifting flight: circle the target at radius r and height h above its feet */
    private void hover(double h, double r, double speed) {
        LivingEntity g = getTarget(); Vec3 want;
        if (g != null) { double a = Math.atan2(getZ() - g.getZ(), getX() - g.getX()) + 0.35 * ((getId() & 1) * 2 - 1); want = g.position().add(Math.cos(a) * r, h, Math.sin(a) * r); }
        else { double f = getY() - floorBelow(); want = position().add(Math.cos(tickCount * 0.01) * 3, f > 12 ? -2 : h + 1 - Math.max(0, f), Math.sin(tickCount * 0.01) * 3); }
        steer(want, speed, 0.1);
    }
    private void steer(Vec3 want, double speed, double grip) {
        Vec3 d = want.subtract(position()); double l = d.length(); Vec3 v = l < 0.1 ? Vec3.ZERO : d.scale(Math.min(speed, l * 0.12) / l);
        setDeltaMovement(getDeltaMovement().lerp(v, grip)); hasImpulse = true;
    }
    @Override public void travel(Vec3 in) {
        if (isEffectiveAi() && isNoGravity()) { move(MoverType.SELF, getDeltaMovement()); calculateEntityAnimation(true); return; } // fliers keep the velocity they steer
        super.travel(in);
    }

    // ---------------------------------------------------------------- choosing and running moves
    private class Fight extends Goal {
        Fight() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            LivingEntity g = getTarget(); if (g == null || isDown() || phaseLock > 0 || code() != 0) return;
            double d = gapTo(g); turn(g.position(), species == Species.BELL_WARDEN ? 5 : 9);
            if (puppet && !flying()) return;
            if (flying()) hover(species == Species.LANTERN_RAY ? 2.2 : species == Species.STORM_ORRERY ? 1.8 : 2.6, 7.5, getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.3);
            else if (d > 4) { if (tickCount % 8 == 0 || getNavigation().isDone()) getNavigation().moveTo(g, 1); if (getNavigation().isDone()) getMoveControl().setWantedPosition(g.getX(), g.getY(), g.getZ(), 1); }
            else getNavigation().stop();
            if (puppet) return;
            if (gap > 0) { gap--; return; }
            Move m = pick(d, hasLineOfSight(g)); if (m == null) return;
            getNavigation().stop(); play(m); ready.put(m, tickCount + m.cooldown); gap = new int[]{26, 14, 8}[Math.min(2, phase)] + random.nextInt(14);
        }
    }
    @Nullable private Move pick(double d, boolean see) {
        List<Move> ok = new ArrayList<>(); int sum = 0;
        for (Move m : Move.values()) {
            if (m.species != species || d < m.min || d > m.max || m.phase == 1 && phase < 1 || m.phase == -1 && phase > 0 || ready.getOrDefault(m, 0) > tickCount || !see && m.min > 0 || m == last && m.cooldown > 0) continue;
            ok.add(m); sum += m.weight;
        }
        int r = sum == 0 ? 0 : random.nextInt(sum);
        for (Move m : ok) if ((r -= m.weight) < 0) return m;
        return null;
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive()) return;
        if (isDown()) { if (downLeft() == 1 && flying()) setNoGravity(true); return; }
        if (flying() && getTarget() == null && code() == 0) hover(species == Species.STORM_ORRERY ? 1.6 : 2.4, 0, 0.12);
        int c = code(); if (c == 0) return;
        t++;
        if (c == INTRO || c == PHASE) { state(sl, c); if (t >= (c == INTRO ? INTRO_TIME : PHASE_TIME)) begin(0); return; }
        Move m = move(); LivingEntity g = getTarget();
        if (g != null && t < m.hits[0] - 3) { turn(g.position(), 12); mark = g.position(); }
        faceYaw = getYRot(); run(sl, m, g);
        if (t >= m.total) begin(0);
    }
    private void state(ServerLevel sl, int c) {
        if (flying()) setDeltaMovement(getDeltaMovement().scale(0.8).add(0, c == PHASE && t < 30 && species == Species.PAPER_REGENT ? 0.03 : 0, 0));
        if (getTarget() != null) turn(getTarget().position(), 6);
        if (c == INTRO && t == 42) { playSound(BossSounds.voice(species), 4f, 1f); shove(sl, 6, 0.3f); }
        if (c == PHASE && t == 34) { playSound(BossSounds.voice(species), 4f, 0.8f); playSound(SoundEvents.GENERIC_EXPLODE, 2f, 0.7f); shove(sl, 9, 0.5f); }
    }
    private void shove(ServerLevel sl, double r, float mul) { for (LivingEntity e : foes(getBoundingBox().inflate(r))) { if (mul > 0.4f) hit(e, mul, 2.2, 0.35); else { e.knockback(1.6, getX() - e.getX(), getZ() - e.getZ()); e.hurtMarked = true; } } }

    // ---- toolbox
    private List<LivingEntity> foes(AABB b) { return level().getEntitiesOfClass(LivingEntity.class, b, e -> HyruleMob.isFoe(e) && !(e instanceof Player p && p.isCreative())); }
    public Vec3 ahead(double d, double side) { double a = Math.toRadians(faceYaw); return position().add(-Math.sin(a) * d - Math.cos(a) * side, 0, Math.cos(a) * d - Math.sin(a) * side); } // side > 0 is its right
    private float power() { return (float) getAttributeValue(Attributes.ATTACK_DAMAGE); }
    public boolean hit(LivingEntity e, float mul, double kb, double up) {
        if (!e.hurt(damageSources().mobAttack(this), power() * mul)) return false;
        if (kb > 0) e.knockback(kb, getX() - e.getX(), getZ() - e.getZ()); if (up > 0) e.setDeltaMovement(e.getDeltaMovement().add(0, up, 0)); e.hurtMarked = true; return true;
    }
    private boolean fresh(LivingEntity e, int every) { Integer w = struck.get(e.getId()); if (w != null && t - w < every) return false; struck.put(e.getId(), t); return true; }
    private void blast(Vec3 c, double r, float mul, double kb, double up) { for (LivingEntity e : foes(new AABB(c, c).inflate(r, 3.5, r))) if (e.distanceToSqr(c.x, e.getY(), c.z) < Mth.square(r + e.getBbWidth() / 2)) hit(e, mul, kb, up); }
    private void arc(double range, double half, float mul, double kb, double up) {
        for (LivingEntity e : foes(getBoundingBox().inflate(range))) { double a = Math.toDegrees(Math.atan2(e.getZ() - getZ(), e.getX() - getX())) - 90; if (gapTo(e) < range + getBbWidth() / 2 && Math.abs(Mth.wrapDegrees(a - faceYaw)) < half) hit(e, mul, kb, up); }
    }
    /** ground shockwave that left the boss at tick t0: jump over it */
    private void ring(int t0, float mul) {
        double r = (t - t0) * RING_SPEED; if (r < 0.5 || r > RING_MAX) return;
        for (LivingEntity e : foes(getBoundingBox().inflate(r + 2, 3, r + 2))) { double d = Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ())); if (Math.abs(d - r) < 0.7 && e.getY() - floorAt(e) < 0.55 && fresh(e, 14)) hit(e, mul, 0.9, 0.35); }
    }
    private double floorAt(Entity e) { BlockPos p = e.blockPosition(); for (int i = 0; i < 4; i++, p = p.below()) { var s = level().getBlockState(p).getCollisionShape(level(), p); if (!s.isEmpty()) return p.getY() + s.max(net.minecraft.core.Direction.Axis.Y); } return e.getY() - 4; }
    private void hazard(int type, Vec3 at, int delay, double r, float mul) {
        BlockPos p = BlockPos.containing(at.x, at.y + 1.5, at.z); int n = 0; while (n++ < 8 && level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) p = p.below();
        if (n < 9) at = new Vec3(at.x, p.getY() + level().getBlockState(p).getCollisionShape(level(), p).max(net.minecraft.core.Direction.Axis.Y), at.z);
        level().addFreshEntity(new Hazard(level(), this, type, at, delay, (float) r, power() * mul));
    }
    private void bolt(int type, Vec3 from, Vec3 to, double speed, float mul, double spreadDeg, float wobble) {
        Shot s = new Shot(level(), this, type, new ItemStack(ModRegistry.shotItem(type)), power() * mul); s.setPos(from.x, from.y, from.z);
        Vec3 d = to.subtract(from).yRot((float) Math.toRadians(-spreadDeg)); s.shoot(d.x, d.y, d.z, (float) speed, wobble); level().addFreshEntity(s);
    }
    private Vec3 chest(LivingEntity g) { return g.getBoundingBox().getCenter().add(g.getDeltaMovement().multiply(4, 0, 4)); }
    private void trample(double grow, float mul, int every) { for (LivingEntity e : foes(getBoundingBox().inflate(grow, 0.4, grow))) if (fresh(e, every)) hit(e, mul, 1.6, 0.35); }

    private void run(ServerLevel sl, Move m, @Nullable LivingEntity g) {
        boolean blow = m.hitsAt(t); double u = species.scale / 16; // blocks per model unit
        if (flying() && m != Move.DIVE && m != Move.CDIVE && m != Move.SAW) { double h = m == Move.STORM ? 6 : m == Move.BEAMS || m == Move.NOVA ? 0 : 2.2; if (m == Move.BEAMS || m == Move.NOVA) steer(new Vec3(getX(), (g != null ? g.getY() : getY()) + h, getZ()), 0.25, 0.15); else if (t < m.hits[0]) hover(h, 7, 0.16); else setDeltaMovement(getDeltaMovement().scale(0.85)); }
        switch (m) {
            case STOMP -> { if (blow) { blast(ahead(3, 1.2), 3.4, 1f, 1, 0.45); thud(1.1f); } }
            case REAR -> { if (blow) { blast(ahead(3.2, 0), 4.2, 1.2f, 1.2, 0.5); thud(0.8f); for (int a = -1; a <= 1; a++) for (int i = 1; i <= 5; i++) { double w = Math.toRadians(faceYaw + a * (phase > 0 ? 34 : 24)), d = 4 + i * 2.2; hazard(Hazard.SPIKE, position().add(-Math.sin(w) * d, 0, Math.cos(w) * d), 4 + i * 4, 1.4, 0.8f); } } }
            case TOLL -> { if (blow) { playSound(BossSounds.TOLL.get(), 5f, 1f); struck.clear(); } for (int h : m.hits) if (t >= h) ring(h, 0.9f); }
            case DROP -> {
                if (t == 14) { Vec3 d = mark.subtract(position()).multiply(1, 0, 1); double l = Math.min(d.length(), 15); d = l < 0.1 ? Vec3.ZERO : d.normalize().scale(l / 16); dir = d; setDeltaMovement(d.x, 0.95, d.z); setOnGround(false); hasImpulse = true; playSound(BossSounds.WHOOSH.get(), 2f, 0.6f); }
                if (t > 14 && t < 32) setDeltaMovement(dir.x, t > 24 ? Math.min(getDeltaMovement().y, -0.75) : getDeltaMovement().y, dir.z);
                if (blow) { setDeltaMovement(Vec3.ZERO); blast(position(), 5.6, 1.4f, 1.6, 0.6); thud(0.6f); struck.clear(); }
                if (t >= 32) ring(32, 0.7f);
            }
            case LAMPS -> { if (blow && g != null) { int i = (t - 16) / 5; double x = (i % 2 * 2 - 1) * 14.2 * u, z = (i / 2 * 2 - 1) * 14.2 * u, a = Math.toRadians(getYRot()); Vec3 f = position().add(-Math.cos(a) * x - Math.sin(a) * z, 34 * u, -Math.sin(a) * x + Math.cos(a) * z); for (int s = phase > 0 ? -1 : 0; s <= (phase > 0 ? 1 : 0); s++) bolt(7, f, chest(g), 0.95, 0.55f, s * 14, 1); playSound(BossSounds.FLAME.get(), 1.6f, 1.3f); } }

            case SNAP -> { if (t == 9) lunge(0.5); if (blow) { blast(ahead(3.6, 0.6), 2.5, 1.1f, 1.2, 0.1); playSound(BossSounds.SNAP.get(), 2.5f, 0.9f); } }
            case HAMMER -> { if (blow) { blast(ahead(3.4, 0), 3.6, 1.3f, 1.2, 0.5); thud(0.8f); for (int i = -1; i <= 1; i++) hazard(Hazard.EMBER, ahead(4.2 - Math.abs(i) * 0.8, i * 2.4), 6, 1.5, 0.25f); } }
            case FLAME -> { if (t == 24) playSound(BossSounds.FLAME.get(), 4f, 0.7f); if (t >= 26 && t <= 66 && t % 4 == 0) { float k = faceYaw; faceYaw += 34 * Mth.cos(Mth.PI * (t - 26) / 20f); for (LivingEntity e : foes(getBoundingBox().inflate(8.5))) { double a = Math.toDegrees(Math.atan2(e.getZ() - getZ(), e.getX() - getX())) - 90; if (Math.abs(Mth.wrapDegrees(a - faceYaw)) < 17 && hasLineOfSight(e) && fresh(e, 8)) { hit(e, 0.4f, 0.5, 0); e.setSecondsOnFire(4); } } faceYaw = k; if (t % 12 == 2) playSound(BossSounds.FLAME.get(), 3f, 1f); } }
            case MORTAR -> { if (blow) { playSound(SoundEvents.GENERIC_EXPLODE, 2f, 1.5f); for (int i = 0; i < (phase > 0 ? 2 : 1); i++) { Vec3 a = g == null ? mark : g.position().add(g.getDeltaMovement().multiply(12, 0, 12)); double s = i == 0 ? 0.8 : 4; hazard(Hazard.POT, a.add(random.nextGaussian() * s, 0, random.nextGaussian() * s), 28, 2.7, 0.85f); } } }
            case SCUTTLE -> { if (t == 12) dir = mark.subtract(position()).multiply(1, 0, 1).normalize(); if (t >= 14 && t < 44) { setDeltaMovement(dir.x * 0.62, getDeltaMovement().y, dir.z * 0.62); hasImpulse = true; trample(0.7, 1f, 30); if (horizontalCollision && t > 18) { t = 44; thud(1f); } } }

            case NEEDLES -> { if (blow && g != null) { int n = t == 38 ? 3 : phase > 0 ? 2 : 1; Vec3 f = ahead(1.6, t == 14 ? 1.4 : t == 26 ? -1.4 : 0).add(0, 26 * u, 0); for (int i = -n; i <= n; i++) bolt(5, f, chest(g), 1.5, 0.5f, i * 9, 0.4f); playSound(BossSounds.THREAD.get(), 2f, 1.2f); } }
            case SNARE -> { if (blow) { playSound(BossSounds.LOOM.get(), 2.5f, 0.8f); hazard(Hazard.SNARE, mark, 22, 2.3, 0.5f); for (int i = 0; i < 3 + phase * 2; i++) { double a = random.nextDouble() * Math.PI * 2, d = 3 + random.nextDouble() * 3; hazard(Hazard.SNARE, mark.add(Math.cos(a) * d, 0, Math.sin(a) * d), 22 + i * 3, 2, 0.5f); } } }
            case SHUTTLES -> { if (t % 12 == 0) playSound(BossSounds.LOOM.get(), 2f, 1.3f); if (t >= 20 && t <= 66) { double r = 15 * u * (t < 36 ? Mth.map(t, 20, 36, 1, 2.7) : t < 52 ? 2.85 : Mth.map(t, 52, 66, 3, 1.6)); for (LivingEntity e : foes(getBoundingBox().inflate(r + 1.5, 0, r + 1.5))) if (Math.abs(Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ())) - r) < 1.1 && fresh(e, 12)) hit(e, 0.55f, 1, 0.15); } }
            case LASH -> { if (t == 11 || t == 23) lunge(0.45); if (blow) { arc(4.8, 65, 0.8f, 0.8, 0.1); playSound(BossSounds.WHOOSH.get(), 2f, 1.3f); } }
            case IMPALE -> { if (m.hitsAt(t + 8)) hazard(Hazard.NEEDLE, g != null ? g.position() : mark, 8, 1.6, 0.85f); }

            case DIVE, CDIVE -> dive(m, g);
            case BLOOM -> { if (blow) { Vec3 d = mark.subtract(position()).multiply(1, 0, 1).normalize(); for (int l = phase > 0 ? -1 : 0; l <= (phase > 0 ? 1 : 0); l++) for (int i = 0; i < 6; i++) { Vec3 q = d.yRot(l * 0.5f).scale(3 + i * 2.4); hazard(Hazard.BLOOM, position().add(q.x, mark.y - getY(), q.z), 10 + i * 4, 1.8, 0.7f); } playSound(BossSounds.CHIME.get(), 3f, 0.9f); } }
            case GLARE -> { if (t == 8) playSound(BossSounds.CHIME.get(), 3f, 0.6f); if (blow) { playSound(BossSounds.CHIME.get(), 4f, 1.5f); for (LivingEntity e : foes(getBoundingBox().inflate(15))) if (hasLineOfSight(e) && e.getViewVector(1).dot(getBoundingBox().getCenter().subtract(e.getEyePosition()).normalize()) > 0.25) { hit(e, 0.35f, 0.4, 0); e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0)); e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1)); } } } // look away
            case TAILWHIP -> { if (blow) { arc(5.4, 181, 1f, 1.8, 0.35); playSound(BossSounds.WHOOSH.get(), 3f, 0.7f); } }
            case VOLLEY -> { if (blow && g != null) { Vec3 f = ahead(23 * u, 0).add(0, 24 * u, 0); for (int i = phase > 0 ? -1 : 0; i <= (phase > 0 ? 1 : 0); i++) bolt(2, f, chest(g), 1.15, 0.5f, i * 12, 0.6f); playSound(BossSounds.CHIME.get(), 2f, 1.3f); } }

            case BOLTS -> { if (blow && g != null) { Vec3 f = ahead(16 * u, 0).add(0, 24 * u, 0); for (int i = phase > 0 ? -1 : 0; i <= (phase > 0 ? 1 : 0); i++) bolt(3, f, chest(g), 0.9, 0.55f, i * 16, 0.3f); playSound(BossSounds.SPARK.get(), 2f, 1.2f); } }
            case SAW -> { if (t == 16) playSound(BossSounds.HUM.get(), 4f, 1.4f); if (t < 18) hover(1.6, 7, 0.2); else if (t < 52 && g != null) { Vec3 d = g.position().subtract(position()).add(0, -0.6, 0); setDeltaMovement(getDeltaMovement().lerp(d.normalize().scale(0.40 + 0.08 * phase), 0.09)); trample(1.4, 0.5f, 9); } else setDeltaMovement(getDeltaMovement().scale(0.8)); }
            case BEAMS -> { if (t == 24) playSound(BossSounds.HUM.get(), 5f, 0.7f); if (t >= 28 && t <= 104) { int n = phase > 0 ? 4 : 2; double y = getY() + BEAM_Y; if (t % 14 == 0) playSound(BossSounds.SPARK.get(), 2f, 0.6f); for (LivingEntity e : foes(getBoundingBox().inflate(BEAM_LEN, 2, BEAM_LEN))) { double dx = e.getX() - getX(), dz = e.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz); if (d > BEAM_LEN || d < 1 || e.getY() > y + 0.35 || e.getY() + e.getBbHeight() < y - 0.35) continue; for (int i = 0; i < n; i++) { double a = beamAngle(t) + i * Math.PI * 2 / n, along = -Math.sin(a) * dx + Math.cos(a) * dz, off = Math.abs(Math.cos(a) * dx + Math.sin(a) * dz); if (along > 0 && off < 0.55 + e.getBbWidth() / 2 && fresh(e, 12)) { hit(e, 0.6f, 0.6, 0.1); break; } } } } }
            case STRIKE -> { if (blow) { playSound(BossSounds.SPARK.get(), 4f, 0.5f); for (int i = 0; i < 6 + phase * 3; i++) { double a = random.nextDouble() * Math.PI * 2, d = i == 0 ? 0 : 2 + random.nextDouble() * 7; Vec3 q = g == null ? mark : g.position(); hazard(Hazard.BOLT, q.add(Math.cos(a) * d, 0, Math.sin(a) * d), 20 + i * 4, 1.9, 0.8f); } } }
            case NOVA -> { if (t == 14) playSound(BossSounds.HUM.get(), 5f, 0.5f); if (t > 14 && t < 42) for (LivingEntity e : foes(getBoundingBox().inflate(11))) { Vec3 d = position().add(0, 1, 0).subtract(e.position()); double l = d.length(); if (l > 2) { e.setDeltaMovement(e.getDeltaMovement().add(d.scale(0.055 / l))); e.hurtMarked = true; } } if (blow) { blast(position(), 7, 1.5f, 2.4, 0.6); playSound(SoundEvents.GENERIC_EXPLODE, 4f, 0.6f); struck.clear(); } if (t >= 44) ring(44, 0.6f); }

            case FAN -> { if (t == 9 || t == 19 || t == 33) lunge(t == 33 ? 0.7 : 0.45); if (blow) { if (t == 36) blast(ahead(3, 0), 3.4, 1.2f, 1.4, 0.4); else arc(4.6, 75, 0.8f, 0.5, 0.05); playSound(BossSounds.PAPER.get(), 2.5f, t == 36 ? 0.7f : 1.1f); } }
            case BLADES -> { if (blow && g != null) { for (int i = -2; i <= 2; i++) bolt(6, ahead(1.6, 0).add(0, 20 * u, 0), chest(g), 1.05, 0.5f, i * 13, 0.3f); playSound(BossSounds.PAPER.get(), 2.5f, 1.4f); } }
            case BLINK -> { if (t == 10) { playSound(BossSounds.PAPER.get(), 3f, 0.6f); sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.5, getZ(), 30, 0.6, 1.4, 0.6, 0.08); } if (t == 12 && g != null) { Vec3 b = g.position().subtract(Vec3.directionFromRotation(0, g.getYRot()).scale(3.2)); if (level().noCollision(this, getDimensions(getPose()).makeBoundingBox(b.x, b.y + 0.1, b.z))) teleportTo(b.x, b.y + 0.1, b.z); turn(g.position(), 360); } if (blow) { arc(4.8, 95, 1.1f, 1.2, 0.2); playSound(BossSounds.WHOOSH.get(), 2.5f, 1f); } }
            case STORM -> { if (t % 12 == 0) playSound(BossSounds.PAPER.get(), 3f, 0.8f); if (t >= 18 && t <= 60 && t % 3 == 0) { double a = random.nextDouble() * Math.PI * 2, d = t % 9 == 0 ? 0.5 : 1 + random.nextDouble() * 7; Vec3 q = g == null ? mark : g.position(); hazard(Hazard.FEATHER, q.add(Math.cos(a) * d, 0, Math.sin(a) * d), 18, 1.4, 0.55f); } }
            case GUST -> { if (blow) { playSound(BossSounds.WHOOSH.get(), 4f, 0.6f); arc(11, 38, 0.35f, 2, 0.35); if (g != null) for (int i = -1; i <= 1; i++) bolt(6, position().add(0, 2, 0), chest(g), 1.1, 0.4f, i * 18, 0.5f); } }
        }
    }
    public static final double BEAM_LEN = 15, BEAM_Y = 0.75;
    /** heading of the first beam in radians (same formula on both sides); one turn in about 4 s: jump each arm as it passes */
    public double beamAngle(double t) { return Math.toRadians(getYRot() + (t - 28) * (phaseNow() > 0 ? 3.4 : 4.6)); }
    private void thud(float pitch) { playSound(BossSounds.SLAM.get(), 4f, pitch); }
    private void lunge(double p) { Vec3 f = Vec3.directionFromRotation(0, getYRot()); setDeltaMovement(getDeltaMovement().add(f.x * p, 0.05, f.z * p)); hasImpulse = true; }
    private void dive(Move m, @Nullable LivingEntity g) {
        if (t < 14) steer(position().add(0, 2.5, 0).subtract(Vec3.directionFromRotation(0, getYRot()).scale(1.5)), 0.22, 0.15);
        if (t == 16) { Vec3 at = g == null ? mark : g.position().add(g.getDeltaMovement().multiply(6, 0, 6)); dir = at.add(0, 0.2, 0).subtract(position()).normalize(); playSound(BossSounds.WHOOSH.get(), 4f, 0.8f); }
        if (t >= 18 && t < 46) { double up = t > 32 ? (t - 32) * 0.03 : 0; Vec3 v = dir.scale(0.95); setDeltaMovement(v.x, onGround() || horizontalCollision ? Math.max(0.1, v.y + up) : v.y + up, v.z); trample(1.3, 1.1f, 40); setYRot((float) Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90); }
        else if (t >= 46) setDeltaMovement(getDeltaMovement().scale(0.86));
    }
}
