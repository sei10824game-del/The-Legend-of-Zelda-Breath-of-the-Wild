package com.hyrulecreatures.boss;

import com.hyrulecreatures.HyruleMob;
import com.hyrulecreatures.ModRegistry;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A marked spot on the ground that goes off after a delay: the circle tells the player where, the filling ring tells when. */
public class Hazard extends Entity {
    public static final int POT = 0, BOLT = 1, SNARE = 2, BLOOM = 3, SPIKE = 4, FEATHER = 5, EMBER = 6, NEEDLE = 7, SHOCK = 8;
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(Hazard.class, EntityDataSerializers.INT), DELAY = SynchedEntityData.defineId(Hazard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Hazard.class, EntityDataSerializers.FLOAT);
    @Nullable private LivingEntity owner; private float damage;

    public Hazard(EntityType<? extends Hazard> t, Level l) { super(t, l); noPhysics = true; }
    public Hazard(Level l, LivingEntity owner, int type, Vec3 at, int delay, float radius, float damage) {
        this(ModRegistry.HAZARD.get(), l); this.owner = owner; this.damage = damage; setPos(at.x, at.y, at.z);
        entityData.set(TYPE, type); entityData.set(DELAY, delay); entityData.set(RADIUS, radius);
    }
    @Override protected void defineSynchedData() { entityData.define(TYPE, 0); entityData.define(DELAY, 20); entityData.define(RADIUS, 2f); }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public boolean shouldBeSaved() { return false; }
    public int type() { return entityData.get(TYPE); }
    public int delay() { return entityData.get(DELAY); }
    public float radius() { return entityData.get(RADIUS); }
    public int linger() { return type() == EMBER ? 80 : type() == SPIKE || type() == NEEDLE || type() == BLOOM ? 22 : 12; }
    @Override public net.minecraft.world.phys.AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(radius(), 10, radius()); }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        int d = delay();
        if (tickCount > d + linger() || owner == null) { discard(); return; }
        if (type() == EMBER) { if (tickCount >= d && tickCount % 10 == 0) strike(sl); if (tickCount % 4 == 0) sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 3, radius() * 0.45, 0.05, radius() * 0.45, 0.01); return; }
        if (tickCount == d) { strike(sl); effects(sl); }
    }
    /** whom a hazard set by `by` may hurt: a boss's everything but its own kind, a player's only what is not on their side */
    public static boolean enemy(LivingEntity by, LivingEntity e) {
        if (!(by instanceof Player)) return HyruleMob.isFoe(e);
        return e != by && e.isAlive() && !(e instanceof Player) && !(e instanceof TamableAnimal t && t.isTame()) && !(e instanceof net.minecraft.world.entity.npc.AbstractVillager) && !e.isAlliedTo(by);
    }
    private void strike(ServerLevel sl) {
        float r = radius();
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, type() == POT || type() == BOLT || type() == FEATHER ? 3 : 1.6, r), x -> enemy(owner, x))) {
            if (e.distanceToSqr(getX(), e.getY(), getZ()) > (r + e.getBbWidth() / 2) * (r + e.getBbWidth() / 2)) continue;
            e.hurt(owner instanceof Player ? damageSources().indirectMagic(this, owner) : owner.isAlive() ? damageSources().mobAttack(owner) : damageSources().magic(), damage);
            switch (type()) {
                case POT, EMBER -> e.setSecondsOnFire(4);
                case SNARE -> { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6)); e.addEffect(new MobEffectInstance(MobEffects.JUMP, 50, 128, false, false)); }
                case BLOOM -> { e.setTicksFrozen(e.getTicksRequiredToFreeze() + 120); e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); }
                case SPIKE, NEEDLE, SHOCK -> { e.setDeltaMovement(e.getDeltaMovement().add(0, 0.55, 0)); e.hurtMarked = true; }
                default -> {}
            }
        }
    }
    private void effects(ServerLevel sl) {
        double x = getX(), y = getY(), z = getZ(), r = radius();
        switch (type()) {
            case POT -> { sl.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.6, z, 3, 0.6, 0.2, 0.6, 0); sl.sendParticles(ParticleTypes.FLAME, x, y + 0.3, z, 40, r * 0.4, 0.2, r * 0.4, 0.09); sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TERRACOTTA.defaultBlockState()), x, y + 0.5, z, 40, 0.5, 0.3, 0.5, 0.2); playSound(SoundEvents.DECORATED_POT_SHATTER, 3f, 0.7f); playSound(SoundEvents.GENERIC_EXPLODE, 1.4f, 1.3f); }
            case BOLT -> { sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.3, z, 50, r * 0.4, 0.5, r * 0.4, 0.4); sl.sendParticles(ParticleTypes.FLASH, x, y + 1, z, 1, 0, 0, 0, 0); playSound(BossSounds.SPARK.get(), 3f, 0.8f + random.nextFloat() * 0.4f); }
            case SHOCK -> { sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.2, z, 24, r * 0.4, 0.1, r * 0.4, 0.02); playSound(BossSounds.SLAM.get(), 2f, 1.1f); }
            case SNARE -> playSound(BossSounds.THREAD.get(), 2f, 0.8f);
            case BLOOM -> { sl.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.6, z, 40, r * 0.4, 0.6, r * 0.4, 0.1); playSound(SoundEvents.GLASS_BREAK, 1.6f, 0.7f); }
            case SPIKE -> { sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), x, y + 0.3, z, 30, r * 0.4, 0.3, r * 0.4, 0.2); playSound(BossSounds.SLAM.get(), 1.4f, 1.5f); }
            case FEATHER -> { sl.sendParticles(ParticleTypes.CRIT, x, y + 0.2, z, 12, 0.4, 0.1, 0.4, 0.2); playSound(BossSounds.PAPER.get(), 0.9f, 1.6f); }
            case NEEDLE -> { sl.sendParticles(ParticleTypes.CRIT, x, y + 0.2, z, 24, 0.5, 0.2, 0.5, 0.4); playSound(BossSounds.SLAM.get(), 1.8f, 1.2f); }
            default -> {}
        }
    }
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() { return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this); }
}
