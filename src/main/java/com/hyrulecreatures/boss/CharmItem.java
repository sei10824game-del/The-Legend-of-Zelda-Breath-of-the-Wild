package com.hyrulecreatures.boss;

import com.hyrulecreatures.*;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** A paper talisman that calls one of the original bosses to the spot it is used on. */
public class CharmItem extends Item {
    private final Species species;
    public CharmItem(Species s) { super(new Properties().stacksTo(16).rarity(Rarity.RARE)); species = s; }
    @Override public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) { t.add(Component.translatable("item.hyrulecreatures.charm.desc").withStyle(ChatFormatting.GRAY)); }
    @Override public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer(); if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        BlockPos at = c.getClickedPos().relative(c.getClickedFace()); var type = ModRegistry.TYPES.get(species).get(); String no = null;
        if (l.getDifficulty() == Difficulty.PEACEFUL) no = "peaceful"; else if (!l.noCollision(type.getAABB(at.getX() + .5, at.getY() + 0.05, at.getZ() + .5))) no = "cramped";
        if (no != null) { if (p != null) p.displayClientMessage(Component.translatable("item.hyrulecreatures.charm." + no).withStyle(ChatFormatting.RED), true); return InteractionResult.FAIL; }
        var boss = type.spawn(l, at, MobSpawnType.TRIGGERED); if (boss == null) return InteractionResult.FAIL;
        if (p != null) { boss.setYRot(p.getYRot() + 180); boss.setYBodyRot(boss.getYRot()); if (!p.getAbilities().instabuild) c.getItemInHand().shrink(1); }
        l.sendParticles(ParticleTypes.FLASH, at.getX() + .5, at.getY() + 1.5, at.getZ() + .5, 1, 0, 0, 0, 0); l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 1.5, at.getZ() + .5, 80, 1.5, 1.5, 1.5, 0.15);
        return InteractionResult.CONSUME;
    }
}
