package com.hyrulecreatures;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.*;

public final class ModRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HyruleCreatures.ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HyruleCreatures.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HyruleCreatures.ID);

    public static final Map<Species, RegistryObject<EntityType<HyruleBiped>>> TYPES = new EnumMap<>(Species.class);

    static {
        for (Species s : Species.values()) {
            TYPES.put(s, ENTITIES.register(s.id, () -> EntityType.Builder.<HyruleBiped>of(
                    (t, l) -> s.original() ? new com.hyrulecreatures.boss.BossMob(t, l, s) : s.flies ? new Keese(t, l, s) : new HyruleBiped(t, l, s), MobCategory.MONSTER)
                    .sized(s.w, s.h).clientTrackingRange(s.original() ? 12 : 10).build(s.id)));
            int[] c = switch (s) { case BOKOBLIN -> new int[]{0xc8452f, 0xe8dcb8}; case MOBLIN -> new int[]{0xa4552f, 0x3a2418};
                case LIZALFOS -> new int[]{0x5a9a3a, 0xe0d08a}; case HINOX -> new int[]{0x7a5a8a, 0xffe14a}; case TALUS -> new int[]{0x8a8478, 0xe0902a};
                case OCTOROK -> new int[]{0xc8452f, 0xffffff}; case WIZZROBE -> new int[]{0x9a2a1e, 0xe8dcb8};
                case LYNEL -> new int[]{0xc89a5a, 0xb8402a}; case CHUCHU -> new int[]{0xd84a30, 0xffd060}; case GUARDIAN -> new int[]{0x6a8a8a, 0x3ae0ff};
                case GIBDO -> new int[]{0xb8a888, 0xff3030}; case HORRIBLIN -> new int[]{0x8a9a78, 0xff3030}; default -> new int[]{0x3a3040, 0xff4040}; };
            for (String suf : new String[]{"horn", "fang", "guts"}) ITEMS.register(s.id + "_" + suf, () -> new Item(new Item.Properties()));
            ITEMS.register(s.id + "_spawn_egg", () -> new ForgeSpawnEggItem(TYPES.get(s), 0xFFFFFF, 0xFFFFFF, new Item.Properties()));
            if (s.hasRanks()) for (int r = 0; r <= s.maxRank(); r++) { int rr = r; ITEMS.register(s.id + "_" + Species.RANKS[r] + "_spawn_egg", () -> new VariantEgg(TYPES.get(s), rr)); }
        }
        JsonObject[] ws = new Gson().fromJson(new InputStreamReader(ModRegistry.class.getResourceAsStream(
                "/assets/" + HyruleCreatures.ID + "/weapons.json")), JsonObject[].class);
        for (JsonObject w : ws) {
            String kind = w.get("kind").getAsString();
            int el = w.has("el") ? w.get("el").getAsInt() : 0;
            if (kind.equals("arrow")) { ITEMS.register(w.get("id").getAsString(), () -> new HyruleArrowItem(el)); continue; }
            if (kind.equals("shield")) { int su = w.get("dur").getAsInt(); ITEMS.register(w.get("id").getAsString(), () -> new ShieldItem(new Item.Properties().durability(su))); continue; }
            if (kind.equals("bow")) { int bd = w.get("dmg").getAsInt(), bu = w.get("dur").getAsInt();
                ITEMS.register(w.get("id").getAsString(), () -> new HyruleBowItem(bu, bd)); continue; }
            AttackKind ak = switch (kind) { case "club", "claymore", "hammer" -> AttackKind.SMASH; case "axe" -> AttackKind.CHOP; case "spear", "halberd" -> AttackKind.THRUST; default -> AttackKind.SLASH; };
            float speed = switch (kind) { case "club", "axe" -> -3.0f; case "hammer" -> -3.3f; case "rod" -> -2.2f; case "claymore" -> -3.2f; case "spear" -> -2.7f; case "halberd" -> -3.0f; default -> -2.4f; };
            int dmg = w.get("dmg").getAsInt(), dur = w.get("dur").getAsInt();
            String wid = w.get("id").getAsString();
            HyruleWeaponItem.Style st = switch (kind) { case "spear", "halberd" -> HyruleWeaponItem.Style.SPEAR; case "claymore", "hammer" -> HyruleWeaponItem.Style.TWO;
                case "club" -> wid.contains("moblin_club") || wid.contains("crusher") ? HyruleWeaponItem.Style.TWO : HyruleWeaponItem.Style.ONE;
                default -> HyruleWeaponItem.Style.ONE; };
            if (kind.equals("rod")) ITEMS.register(wid, () -> new HyruleRodItem(dmg, dur, speed, el));
            else ITEMS.register(wid, () -> new HyruleWeaponItem(dmg, dur, speed, ak, st, el));
        }
    }

    public static final RegistryObject<EntityType<StalHead>> STAL_HEAD = ENTITIES.register("stal_head", () -> EntityType.Builder.<StalHead>of(StalHead::new, MobCategory.MISC)
            .sized(0.6f, 0.6f).clientTrackingRange(8).build("stal_head"));
    public static final RegistryObject<EntityType<Shot>> SHOT = ENTITIES.register("shot", () -> EntityType.Builder.<Shot>of(Shot::new, MobCategory.MISC)
            .sized(0.3f, 0.3f).clientTrackingRange(6).updateInterval(2).build("shot"));
    public static final RegistryObject<EntityType<com.hyrulecreatures.boss.Hazard>> HAZARD = ENTITIES.register("hazard", () -> EntityType.Builder.<com.hyrulecreatures.boss.Hazard>of(com.hyrulecreatures.boss.Hazard::new, MobCategory.MISC)
            .sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(20).fireImmune().noSummon().build("hazard"));
    private static final String[] SHOT_IDS = {"shot_rock", "shot_fire", "shot_ice", "shot_elec"};
    private static final List<RegistryObject<Item>> SHOT_ITEMS = new ArrayList<>();
    static { for (Species s : Species.values()) if (s.original()) { ITEMS.register(s.id + "_charm", () -> new com.hyrulecreatures.boss.CharmItem(s)); ITEMS.register(com.hyrulecreatures.boss.RelicItem.id(s), () -> new com.hyrulecreatures.boss.RelicItem(s)); } }
    static { for (String id : SHOT_IDS) SHOT_ITEMS.add(ITEMS.register(id, () -> new Item(new Item.Properties()))); }
    /** type 0 rock, 1 fire, 2 ice, 3 elec */
    public static Item shotItem(int type) { return SHOT_ITEMS.get(Math.max(0, Math.min(3, type))).get(); }

    private static boolean isVariantEgg(String path) { return path.endsWith("_spawn_egg") && java.util.Arrays.stream(Species.RANKS).anyMatch(r -> path.contains("_" + r + "_spawn_egg")); }
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + HyruleCreatures.ID))
            .icon(() -> new ItemStack(ITEMS.getEntries().stream().filter(e -> e.getId().getPath().equals("master_sword")).findFirst().get().get()))
            .displayItems((p, o) -> ITEMS.getEntries().stream().filter(e -> !e.getId().getPath().startsWith("shot_") && !isVariantEgg(e.getId().getPath()))
                    .forEach(e -> o.accept(e.get().getDefaultInstance()))).build());
    public static final RegistryObject<CreativeModeTab> TAB_VARIANTS = TABS.register("variants", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + HyruleCreatures.ID + ".variants"))
            .icon(() -> new ItemStack(ITEMS.getEntries().stream().filter(e -> e.getId().getPath().equals("lynel_silver_spawn_egg")).findFirst().get().get()))
            .displayItems((p, o) -> ITEMS.getEntries().stream().filter(e -> isVariantEgg(e.getId().getPath()))
                    .forEach(e -> o.accept(e.get().getDefaultInstance()))).build());

    private ModRegistry() {}
}
