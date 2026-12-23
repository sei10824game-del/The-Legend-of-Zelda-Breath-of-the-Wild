# Hyrule Creatures (Minecraft 1.20.1 / Forge 47)

BotW + TotK creatures & weapons. TotK variants take priority over BotW.

- Assets are generated: `python3 tools/gen_assets.py` (models spec, textures, lang, weapons, biome spawns). Add a species = add an entry in `SPECIES`/`PAL` + a `Species` enum entry.
- Rank (red/blue/black/silver/gold) scales HP/damage and picks weapons. Stagger: a hit ≥35% max HP or 4 hits within ~1.5s knocks the mob down (80 ticks, takes 1.5x damage).
- Attack styles: SMASH / SLASH (3-hit combo) / THRUST / SPIN / BITE, each with its own keyframed animation (`CreatureModel`).
- Every non-mod mob is hostile to these mobs and vice versa (`FactionEvents`).

## Done
Bokoblin, Moblin, Lizalfos, Keese, Hinox (rock throw), Talus (rock throw), Gibdo, Horriblin, Octorok, Wizzrobe (Blizzrobe, Thunder), Lynel, Chuchu, Guardian Stalker, Stalkoblin, Stalmoblin, Stalizalfos, Yiga Footsoldier, Blademaster, Soldier/Captain Construct, Frox, Stalhinox, Master Kohga, 4 Blight Ganons, Calamity Ganon, Phantom Ganon, Gleeok; Molduga, Molduking, Gloom Hands, Like Like, Marbled Gohma, Colgera, Queen Gibdo, Flux/Seized Construct, Boss Bokoblin; Twilight Princess: Bulblin (+King), Stalhound, Shadow Beast, Redead, Poe, Tektite, Peahat, Bubbles, Dodongo, Helmasaur, Dark Nut, Death Sword, Zant, Ganondorf, Diababa, Fyrus, Armogohma, Argorok, Aeralfos, Dinolfos, Kargarok; Skyward Sword: Stalfos, Stalmaster, Dinolfos, Aeralfos, Armos, Beamos, Skulltula, Deku Baba, Cursed Bokoblin, Ghirahim, Demise, Moldarach, Koloktos, Scaldera, The Imprisoned (3 heads, elemental breath); 57 weapons (melee, bows, shields; mobs block with shields); monster-part drops (horn/fang/guts per species); ranged system (SHOOT: arrows, rocks, fire/ice/spark balls, returning boomerang).
## Status
- 129 species (BotW, TotK, Skyward Sword, Twilight Princess, and 6 original bosses) incl. Stalhorse, Boss Bokoblin (own model); 134 weapons/bows/shields/rods/arrows (incl. Zonaite, rusty, Royal Guard sets).
- Original bosses made for this mod: Walking Belfry (tolls and drops on you; shoot the clapper under the bell), Kiln-Backed Crab (fire; chill it or shoot the kiln door behind), Loom Shade (needle fans; burns), Lantern Ray (ice; shoot its lantern), Storm Orrery (lightning; loses its rings at half health), Paper Regent (refolds from courtier into crane at half health; burns).
- Hit an enemy's magic bolt or thrown rock with a melee swing to bat it back at the shooter (x1.5 damage; stuns the Storm Orrery, Loom Shade and Paper Regent).
- Colour ranks only for species that have them in the games. Yiga carry blade and bow and swap by distance.
- Per-species moves: Lynel gallop trample / rear-up, giant stomp shockwave, Moblin rush slow, Gibdo grab, Lizalfos tail launch; roar telegraph.
- Weak points/ambushes: Talus ore, Hinox/Frox eye (or a bomb), Lynel face (not while it aims a bow), Colgera's underside after melting the ice with fire, Gibdo brittle under fire/lightning, Like Like fire, Gloom Hands explosions (their defeat calls Phantom Ganon), Horriblin/Chuchu ceiling ambush, Evermean posing as a tree, Rock Like crust (explosions), Mucktorok's sludge (water or a beating), Demon Dragon from above, Dark Beast Ganon from the flank or with spectral arrows, Blizzeta fire.
- Boss transformations: Demon King Ganondorf splits off phantoms at half health and becomes the Demon Dragon; Stallord's skull breaks loose and flies. Igneo/Frost Talus burn/freeze whoever touches them until cooled/thawed.
- Every weapon has its own shaped recipe; `gen_assets.py` asserts that no two share a grid.
- Self test: `./gradlew runServer -Pselftest=` crafts all weapons and shoots every weak point with real arrows (hits and misses); `./gradlew runClient -Pselftest=` (or `=lynel,frox`) puts a real player in iron armour in front of each creature and prints hits and damage. A single creature hit never takes more than 80% of a player's max health.
- Visual check: `-Pshowcase` writes poses, face close-ups (`*_face.png`) and side shots into `run/screenshots`.
## TODO
Hand-painted textures, dedicated sounds, 3D weapon models, Zonai weapon effects, gameplay balance pass.
## Visual check (dev)
`./gradlew runClient -Pshowcase` (or `-Pshowcase=frox,talus` for some species, all variants) (needs a world copied to `run/saves/showcase`, e.g. from `runServer`) screenshots every creature/pose to `run/screenshots` (client-side only, no server mobs). Under Xvfb: `Xvfb :99 &; DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 ...`.

## Variants
Only variants that exist in the games (`Species.maxRank()` / `RANKED` in `gen_assets.py`, keep both in sync). Creative tab "Hyrule Creatures: Variants" holds one spawn egg per species and rank (e.g. Silver Lynel). Elemental variants (Fire/Ice/Shock Lizalfos, Fire/Ice/Electric Keese) are separate species. `/summon hyrulecreatures:lynel ~ ~ ~ {Rank:3}` also fixes the rank.

## GeckoLib decision
Not migrated: the current rig (spec JSON + procedural poses) already covers 100 species with keyframed attacks. GeckoLib would require hand-authoring a .geo.json model and .animation.json for every species in Blockbench (~100 files) plus a new dependency. Recommended only for a handful of hero creatures (Lynel, Hinox, Guardian, Gleeok) if hand-made animation is wanted.

## Fusion
Hold a Hyrule weapon, put any material in the off-hand, sneak + right-click: the material is consumed, the weapon gains attack (monster horn +4, fang +3, guts +2, blaze rod/diamond +4, other items +2), an element if the material is elemental (fire/ice/shock), and recovers some durability. One fusion per weapon.
