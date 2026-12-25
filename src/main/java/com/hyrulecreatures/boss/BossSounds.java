package com.hyrulecreatures.boss;

import com.hyrulecreatures.HyruleCreatures;
import com.hyrulecreatures.Species;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.*;

/** Sounds synthesised by tools/gen_sounds.py. */
public final class BossSounds {
    public static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HyruleCreatures.ID);
    private static RegistryObject<SoundEvent> of(String id) { return ALL.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(HyruleCreatures.ID, id))); }
    public static final RegistryObject<SoundEvent> TOLL = of("toll"), SLAM = of("slam"), STEP = of("step"), FALL = of("fall"), WHOOSH = of("whoosh"), FLAME = of("flame"), SNAP = of("snap"), LOOM = of("loom"), THREAD = of("thread"),
        CHIME = of("chime"), SPARK = of("spark"), HUM = of("hum"), PAPER = of("paper"), V_BELL = of("voice_bell"), V_CRAB = of("voice_crab"), V_LOOM = of("voice_loom"), V_RAY = of("voice_ray"), V_ORRERY = of("voice_orrery"), V_PAPER = of("voice_paper");
    public static SoundEvent voice(Species s) { return (switch (s) { case BELL_WARDEN -> V_BELL; case KILN_CRAB -> V_CRAB; case LOOM_SHADE -> V_LOOM; case LANTERN_RAY -> V_RAY; case STORM_ORRERY -> V_ORRERY; default -> V_PAPER; }).get(); }
    private BossSounds() {}
}
