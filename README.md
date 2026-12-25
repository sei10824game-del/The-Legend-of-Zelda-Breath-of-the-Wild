# Hyrule Creatures (Minecraft 1.20.1 / Forge 47)

BotW + TotK creatures & weapons. TotK variants take priority over BotW.

- Assets are generated: `python3 tools/gen_assets.py` (models spec, textures, lang, weapons, biome spawns). Add a species = add an entry in `SPECIES`/`PAL` + a `Species` enum entry.
- Rank (red/blue/black/silver/gold) scales HP/damage and picks weapons. Stagger: a hit ≥35% max HP or 4 hits within ~1.5s knocks the mob down (80 ticks, takes 1.5x damage).
- Attack styles: SMASH / SLASH (3-hit combo) / THRUST / SPIN / BITE, each with its own keyframed animation (`CreatureModel`).
- Every non-mod mob is hostile to these mobs and vice versa (`FactionEvents`).

## Done
Bokoblin, Moblin, Lizalfos, Keese, Hinox (rock throw), Talus (rock throw), Gibdo, Horriblin, Octorok, Wizzrobe (Blizzrobe, Thunder), Lynel, Chuchu, Guardian Stalker, Stalkoblin, Stalmoblin, Stalizalfos, Yiga Footsoldier, Blademaster, Soldier/Captain Construct, Frox, Stalhinox, Master Kohga, 4 Blight Ganons, Calamity Ganon, Phantom Ganon, Gleeok; Molduga, Molduking, Gloom Hands, Like Like, Marbled Gohma, Colgera, Queen Gibdo, Flux/Seized Construct, Boss Bokoblin; Twilight Princess: Bulblin (+King), Stalhound, Shadow Beast, Redead, Poe, Tektite, Peahat, Bubbles, Dodongo, Helmasaur, Dark Nut, Death Sword, Zant, Ganondorf, Diababa, Fyrus, Armogohma, Argorok, Aeralfos, Dinolfos, Kargarok; Skyward Sword: Stalfos, Stalmaster, Dinolfos, Aeralfos, Armos, Beamos, Skulltula, Deku Baba, Cursed Bokoblin, Ghirahim, Demise, Moldarach, Koloktos, Scaldera, The Imprisoned (3 heads, elemental breath); 57 weapons (melee, bows, shields; mobs block with shields); monster-part drops (horn/fang/guts per species); ranged system (SHOOT: arrows, rocks, fire/ice/spark balls, returning boomerang).
## Original bosses
Craft a summoning charm (`<boss>_charm`) and use it on open ground. Each boss has an intro with a title card, 5 to 6 moves, a phase change at 50 % and a rage at 20 % health, always drops its relic weapon (right-click ability) and counts towards an advancement.

| Boss | Moves | Weak point (stuns) | Relic |
|---|---|---|---|
| Kanemori | stomp, rearing stone spikes, bell shockwaves (jump!), body slam, lantern volley | shoot the ghost light hanging below the bell | Mallet: shockwave |
| Higama | claw snap, double hammer, sweeping flame, pot mortar, sideways charge | any ice, or shoot the kiln door from behind | Fire Tongs: flame cone |
| Oribe | needle fans, thread snares, orbiting shuttles, four-armed slashes, phase 2: spider limbs | fire, or bat its needles back | Golden Needle: five needles |
| Miotsukushi | dive, ice blossoms, blinding flare (look away), tail whip, ice bolts | shoot the great lantern from the front | Lantern Pole: ice blossoms |
| Tenkyu | orb volley, ring saw, rotating beams (jump), lightning field, phase 2: collapsing nova | bat its orbs back; phase 2 or during the beams: shoot the bare core | Star Ring: lightning |
| Shikigami | fan combo, paper blades, blink behind you; phase 2 as a crane: dive, feather rain, gusts | fire, or bat its blades back | Crane Fan: gust dash |

How it works (packages `boss` and `client.boss`, separate from the box models of the other creatures):
- `tools/gen_bosses.py` (toolkit `boss_mesh.py`, materials `boss_mats.py`) builds smooth meshes with procedural textures, baked ambient occlusion and glow maps, writes the keyframe clips, and cuts the item icons out of the same meshes. `--preview DIR` renders them without the game. `tools/gen_sounds.py` synthesises the sounds.
- `Rig` loads a mesh, `BossAnim` plays clips with cross-fades, plants the feet in the world with two-bone IK and swings everything that dangles on springs; `BossFx` draws light (rings, beams, trails).
- `Move` is the list of moves: length, blow ticks, range, weight, cooldown. A clip of the same name and length must exist; the self test checks this.
- `Hazard` is a marked spot that goes off after a delay (falling pot, lightning, snare, ice, spikes, feathers).
- `./gradlew runClient -Pfilm=kiln_crab:snap,flame` (or `-Pfilm=relics`) films moves into `run/screenshots/film_*.png`.

## Status
- 129 species (BotW, TotK, Skyward Sword, Twilight Princess, and 6 original bosses) incl. Stalhorse, Boss Bokoblin (own model); 134 weapons/bows/shields/rods/arrows (incl. Zonaite, rusty, Royal Guard sets).
- Six original bosses made for this mod, with their own engine (see below): Kanemori the Walking Belfry, Higama the Kiln-Backed Crab, Oribe the Loom Shade, Miotsukushi the Lantern Ray, Tenkyu the Storm Orrery, Shikigami the Paper Regent.
- Hit an enemy's magic bolt or thrown rock with a melee swing to bat it back at the shooter (x1.5 damage; the Storm Orrery, Loom Shade and Paper Regent are stunned by their own bolts).
- Colour ranks only for species that have them in the games. Yiga carry blade and bow and swap by distance.
- Per-species moves: Lynel gallop trample / rear-up, giant stomp shockwave, Moblin rush slow, Gibdo grab, Lizalfos tail launch; roar telegraph.
- Weak points/ambushes: Talus ore, Hinox/Frox eye (or a bomb), Lynel face (not while it aims a bow), Colgera's underside after melting the ice with fire, Gibdo brittle under fire/lightning, Like Like fire, Gloom Hands explosions (their defeat calls Phantom Ganon), Horriblin/Chuchu ceiling ambush, Evermean posing as a tree, Rock Like crust (explosions), Mucktorok's sludge (water or a beating), Demon Dragon from above, Dark Beast Ganon from the flank or with spectral arrows, Blizzeta fire.
- Boss transformations: Demon King Ganondorf splits off phantoms at half health and becomes the Demon Dragon; Stallord's skull breaks loose and flies. Igneo/Frost Talus burn/freeze whoever touches them until cooled/thawed.
- Every weapon has its own shaped recipe; `gen_assets.py` asserts that no two share a grid.
- Self test: `./gradlew runServer -Pselftest=` crafts all weapons and shoots every weak point with real arrows (hits and misses); `./gradlew runClient -Pselftest=` (or `=lynel,frox`) puts a real player in iron armour in front of each creature and prints hits and damage. A single creature hit never takes more than 80% of a player's max health.
- Visual check: `-Pshowcase` writes poses, face close-ups (`*_face.png`) and side shots into `run/screenshots`.
## TODO
Dedicated sounds for the other creatures, 3D weapon models, Zonai weapon effects, gameplay balance pass.
## Visual check (dev)
`./gradlew runClient -Pshowcase` (or `-Pshowcase=frox,talus` for some species, all variants) (needs a world copied to `run/saves/showcase`, e.g. from `runServer`) screenshots every creature/pose to `run/screenshots` (client-side only, no server mobs). Under Xvfb: `Xvfb :99 &; DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 ...`.

## Variants
Only variants that exist in the games (`Species.maxRank()` / `RANKED` in `gen_assets.py`, keep both in sync). Creative tab "Hyrule Creatures: Variants" holds one spawn egg per species and rank (e.g. Silver Lynel). Elemental variants (Fire/Ice/Shock Lizalfos, Fire/Ice/Electric Keese) are separate species. `/summon hyrulecreatures:lynel ~ ~ ~ {Rank:3}` also fixes the rank.

## GeckoLib decision
Not migrated: the current rig (spec JSON + procedural poses) already covers 100 species with keyframed attacks. GeckoLib would require hand-authoring a .geo.json model and .animation.json for every species in Blockbench (~100 files) plus a new dependency. Recommended only for a handful of hero creatures (Lynel, Hinox, Guardian, Gleeok) if hand-made animation is wanted.

## Fusion
Hold a Hyrule weapon, put any material in the off-hand, sneak + right-click: the material is consumed, the weapon gains attack (monster horn +4, fang +3, guts +2, blaze rod/diamond +4, other items +2), an element if the material is elemental (fire/ice/shock), and recovers some durability. One fusion per weapon.
