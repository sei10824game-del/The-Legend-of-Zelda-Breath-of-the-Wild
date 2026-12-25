package com.hyrulecreatures.boss;

import com.hyrulecreatures.*;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

/** A boss's weapon in the player's hands: a melee weapon with a scaled-down version of one of its moves on right-click. */
public class RelicItem extends HyruleWeaponItem {
    public final Species of;
    public RelicItem(Species s) {
        super(switch (s) { case BELL_WARDEN -> 15; case KILN_CRAB -> 10; case STORM_ORRERY -> 11; default -> 9; }, 900, s == Species.BELL_WARDEN ? 0.9f : 1.6f, s == Species.BELL_WARDEN ? AttackKind.SMASH : AttackKind.SLASH, Style.ONE, s == Species.KILN_CRAB ? 1 : s == Species.LANTERN_RAY ? 2 : 0); of = s;
    }
    public static String id(Species s) { return switch (s) { case BELL_WARDEN -> "tollhammer"; case KILN_CRAB -> "fire_tongs"; case LOOM_SHADE -> "loom_needle"; case LANTERN_RAY -> "lantern_pole"; case STORM_ORRERY -> "star_ring"; default -> "crane_fan"; }; }
    private int cooldown() { return switch (of) { case LOOM_SHADE -> 30; case PAPER_REGENT -> 50; case STORM_ORRERY -> 120; default -> 80; }; }
    @Override public Rarity getRarity(ItemStack s) { return Rarity.EPIC; }
    @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { super.appendHoverText(s, l, t, f); t.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GOLD)); }

    @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        ItemStack st = p.getItemInHand(h); p.swing(h, true); p.getCooldowns().addCooldown(this, cooldown());
        if (of == Species.PAPER_REGENT) { Vec3 v = p.getLookAngle(); p.setDeltaMovement(v.x * 1.5, Math.max(0.45, v.y * 1.1), v.z * 1.5); p.fallDistance = 0; } // movement is the client's call
        if (l instanceof ServerLevel sl) { cast(sl, p); st.hurtAndBreak(2, p, q -> q.broadcastBreakEvent(h)); }
        return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
    }
    /** the ability; public so that the self test can call it */
    public void cast(ServerLevel l, Player p) {
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot()), at = p.position(); SoundEvent snd;
        switch (of) {
            case BELL_WARDEN -> { l.addFreshEntity(new Hazard(l, p, Hazard.SHOCK, at, 3, 6.5f, 10)); snd = BossSounds.TOLL.get(); }
            case KILN_CRAB -> {
                for (LivingEntity e : around(l, p, 7)) if (e.position().subtract(at).normalize().dot(look) > 0.75 && p.hasLineOfSight(e)) { e.hurt(l.damageSources().indirectMagic(p, p), 8); e.setSecondsOnFire(6); }
                Vec3 v = p.getLookAngle(), o = p.getEyePosition().add(0, -0.3, 0); for (int i = 1; i < 14; i++) l.sendParticles(i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, o.x + v.x * i * .5, o.y + v.y * i * .5, o.z + v.z * i * .5, 7, i * .06, i * .05, i * .06, 0.02); snd = BossSounds.FLAME.get();
            }
            case LOOM_SHADE -> { for (int i = -2; i <= 2; i++) { Shot s = new Shot(l, p, 5, new ItemStack(ModRegistry.shotItem(5)), 6); s.shootFromRotation(p, p.getXRot(), p.getYRot() + i * 7, 0, 2f, 0.3f); l.addFreshEntity(s); } snd = BossSounds.THREAD.get(); }
            case LANTERN_RAY -> { for (int i = 0; i < 6; i++) l.addFreshEntity(new Hazard(l, p, Hazard.BLOOM, at.add(look.scale(2.2 + i * 1.9)), 3 + i * 2, 1.7f, 7)); snd = BossSounds.CHIME.get(); }
            case STORM_ORRERY -> { var near = around(l, p, 14); near.sort(Comparator.comparingDouble(p::distanceToSqr)); int i = 0; for (LivingEntity e : near) if (i < 6 && p.hasLineOfSight(e)) l.addFreshEntity(new Hazard(l, p, Hazard.BOLT, e.position(), 6 + i++ * 3, 1.8f, 12)); snd = BossSounds.SPARK.get(); }
            default -> { for (LivingEntity e : around(l, p, 5)) { e.hurt(l.damageSources().indirectMagic(p, p), 5); e.knockback(2.2, p.getX() - e.getX(), p.getZ() - e.getZ()); } p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false)); l.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, 30, 0.8, 0.4, 0.8, 0.12); snd = BossSounds.WHOOSH.get(); }
        }
        l.playSound(null, at.x, at.y, at.z, snd, SoundSource.PLAYERS, 1.2f, 1.1f);
    }
    private static List<LivingEntity> around(ServerLevel l, Player p, double r) { return l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> Hazard.enemy(p, e)); }
}
