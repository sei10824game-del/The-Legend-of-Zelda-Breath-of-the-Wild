package com.hyrulecreatures.client;

import com.hyrulecreatures.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HyruleCreatures.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void bows(net.minecraftforge.client.event.ModelEvent.RegisterAdditional e) {}

    @SubscribeEvent
    public static void clientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) {
        e.enqueueWork(() -> ModRegistry.ITEMS.getEntries().stream().filter(r -> r.get() instanceof net.minecraft.world.item.ShieldItem).forEach(r ->
            net.minecraft.client.renderer.item.ItemProperties.register(r.get(), new net.minecraft.resources.ResourceLocation("blocking"),
                    (st, lv, en, seed) -> en != null && en.isUsingItem() && en.getUseItem() == st ? 1f : 0f)));
        e.enqueueWork(() -> ModRegistry.ITEMS.getEntries().stream().filter(r -> r.get() instanceof HyruleBowItem).forEach(r -> {
            net.minecraft.client.renderer.item.ItemProperties.register(r.get(), new net.minecraft.resources.ResourceLocation("pull"),
                    (st, lv, en, seed) -> en == null || en.getUseItem() != st ? 0f : (st.getUseDuration() - en.getUseItemRemainingTicks()) / 20f);
            net.minecraft.client.renderer.item.ItemProperties.register(r.get(), new net.minecraft.resources.ResourceLocation("pulling"),
                    (st, lv, en, seed) -> en != null && en.isUsingItem() && en.getUseItem() == st ? 1f : 0f);
        }));
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (Species s : Species.values()) if (!s.original()) e.registerLayerDefinition(HyruleRenderer.layer(s), () -> Spec.get(s.id).layer());
    }
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModRegistry.STAL_HEAD.get(), StalHeadRenderer::new);
        e.registerEntityRenderer(ModRegistry.SHOT.get(), com.hyrulecreatures.client.boss.ShotRenderer::new);
        e.registerEntityRenderer(ModRegistry.HAZARD.get(), com.hyrulecreatures.client.boss.HazardRenderer::new);
        ModRegistry.TYPES.forEach((s, t) -> e.registerEntityRenderer(t.get(), ctx -> s.original() ? new com.hyrulecreatures.client.boss.BossRenderer(ctx, s) : new HyruleRenderer(ctx, s)));
    }
}
