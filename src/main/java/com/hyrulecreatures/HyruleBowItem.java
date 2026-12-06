package com.hyrulecreatures;

import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;

public class HyruleBowItem extends BowItem {
    public final int dmg;
    public HyruleBowItem(int durability, int dmg) { super(new Item.Properties().durability(durability)); this.dmg = dmg; }

    /** Player-fired arrows scale with the bow's damage; Zonaite bows also pierce through two targets and glow. */
    @Override public net.minecraft.world.entity.projectile.AbstractArrow customArrow(net.minecraft.world.entity.projectile.AbstractArrow arrow) {
        arrow.setBaseDamage(2.0 + dmg * 0.25);
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this);
        if (key != null && key.getPath().startsWith("zonai")) { arrow.setPierceLevel((byte) 2); arrow.setGlowingTag(true); }
        return arrow;
    }
}
