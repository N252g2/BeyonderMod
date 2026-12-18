# How the Beyonder mod is put together

This is the map for anyone adding to the mod: where each system lives, how the pieces talk, and
step-by-step recipes for the things that get added most often (a pathway, an ability, a potion, an
item, a block, a building). It describes the code as it is; keep it current when a system changes.

## Layout

```
src/main/java/io/github/n252g2/beyonder/
  Beyonder.java          entry point: the registers, then everything wired up in order
  content/               what gets registered
    TingenBlocks           hand-made blocks (street furniture, street stones, roofs, Apothecary Bench)
    CityBlocks             the generated city block set (tools/gen_city_blocks.py draws them)
    BeyonderItems          every item that isn't a block: potions, ingredients, formulas, coins, weapons, clothing
    BeyonderTab            the creative tab
  core/                  the rules every pathway shares (server side unless noted)
    Pathway                the pathways and their Sequence names
    BeyonderData           a player's Beyonder state (an attachment, saved, kept on death)
    Beyonders              Spirituality, Spirit Vision, potions, loss of control, the per-second tick
    Acting, Act            digestion by acting out your Sequence
    Ability, Abilities     active powers: the base class, the registry and the rules for using one
    AbilityKind            attack, defence, healing or utility, by power id (the first three go on the bar)
    AbilityBar, ...Data    the ability bar's nine slots (keys 1 to 9): rules, filling, syncing
    PathwayPowers          a pathway's hooks: every second, on reaching a Sequence, its traits, its regen
    Traits                 attribute bonuses a pathway gives (kept in place once a second)
    Timed                  short-lived marks on entities (a flag, a link to another entity, charges) for powers
    TingenWeather          smog days, worked out from the day so server and every client agree without syncing
    Corruption             death: the trial life, rising as a monster, corruption's ranks and gifts, life waves
    Bearings               directions and distances in words, for powers that point somewhere
    Balance, BeyonderConfig  every tunable number, and the server config they come from
    Characters, CharacterData, CharacterNames, Appearance, Background   the character a player makes
    Equipment*, EquipmentRules   clothing, weapon, ammo, accessory and belt slots; drawing and sheathing
    PlayerAnim             the body animations the server asks clients to play
  anim/                  player body animation, plain Java (no game classes) so tools/anim runs the same code
    Bearing                the five ways of carrying oneself: rest pose, walk and run gaits, fidgets, weapon manner
    Motion                 a body's state tick by tick (stride, air, water, ladder, mount, hands, fidgets), eased
    BodyAnimator           Motion + Bearing -> Pose, for every state a player can be in
    Fidget                 idle gestures, keyframed by where the hands reach on the body
    Pose, Rig              the pose (limbs, root sway, first-person hand sway) and placing the model's parts for it
    Face, FacePainter      the face from tick to tick (blinks, gaze, talking, expressions) and painting it on a skin
  combat/                melee combat (Better Combat style), common to both sides
    Moveset, Movesets      each weapon kind's combo (hitbox, arc, timing, damage), reach, guard; who fights how
    Clip                   the names of the swing animations (the poses are client/combat/CombatClips)
    CombatTargets          what a swing hits: an oriented box against hitboxes, cut to the arc, in sight
    Combat                 the server: starting swings, checking and dealing strikes, the guard, parries, staggers
    CombatRegistry         the sounds and the Staggered effect
  pathway/
    seer/                  the Seer pathway, Sequences 9 to 7 (abilities in their own files)
    apprentice/ ... arbiter/   the other 21 pathways, Sequences 9 and 8 each: one <Id>Pathway class holding
                           the acts, the abilities (as nested classes), the passives and the traits
  brewing/               potion formulas and the brewing checks
  vfx/                   Vfx: the server's side of visual effects (one packet per effect, a colour, a power)
  item/, block/          item and block classes
  net/                   packets, and ClientInbox (what the server has told this client)
  server/                commands, server events, loot, crimson nights (CrimsonNights); city/ builds Tingen in a world
  client/                everything only the game client does: HUD, screens, rendering, keys, sky and grading
                           (GradingRenderer runs the post shader: grade, smog, Spirit Vision, potion visions and
                           Madness, what losing control does to your sight); BeyonderTitleScreen replaces the
                           title screen with the painted night over Tingen (tools/gen_title.py); LoadingScene
                           draws the night train over the connecting, terrain, world and saving screens
                           (tools/gen_loading.py), with tips from the evening paper
    vfx/                   VfxClient builds each effect from Beyonder's particle sprites; Fx and VfxParticle draw them
    menu/                  the Tab menu (BeyonderMenuScreen and its pages: character, stats, map, friends, party,
                           company, players, guide); map/ has the explored-land map and the city plan loader
  social/                friends and companies (SocialData, saved with the world), parties (in memory), their
                           rules, commands and the menu's snapshot (Social)
  stats/                 trained stats (Stat, StatsData, PlayerStats: training, bonuses as attribute modifiers,
                           Agility's sprint-only boost), stamina (Stamina, the beyonder:max_stamina attribute in
                           StatAttributes), /beyonder stats (StatsCommand)
  corrupted/             the Corrupted (night monsters): Corrupted registers their types, eggs, the Bleeding
                           effect, attributes and spawn rules; CorruptedMob is their base (goals, swing and
                           skill animation events, wind-ups, voices, no friendly fire); one class per kind
                           holds its skills. Spawns: data/beyonder/neoforge/biome_modifier/corrupted.json
  fog/                   the space above the gray fog: GrayFog (the dimension beyonder:gray_fog, the ritual
                           (crouched four-step circle), rising, leaving, being torn back, convening, the rules up
                           there, chat by card), FogRoles (who holds which card, saved), MindTrip (where a body was
                           left), FogPalace (builds the palace once; seats in the order of the cards), Prayers
                           (honorific names, candle rituals, prayers heard, answered and blessed above), Vessel (the
                           body left behind), FogSeat
                           and HighChairBlock (sitting), BronzeTableBlock, FogCommand. Client: GrayFogClient (the
                           dimension's look, the journey's fades, veils, card names over the table) and
                           client/vfx/GrayFogMist (all the mist, as particles). Data: dimension, dimension_type and
                           worldgen/biome gray_fog.json
  npc/                   townsfolk: Townsfolk (passers-by: random looks suited to a bearing, street strolling,
                           chatting in pairs, fleeing monsters, unhurtable, never saved) and TownsfolkSpawner
                           (their type and egg, and bringing them in around players in the city by time of day).
                           Drawn by client/TownsfolkRenderer with the player model and CharacterSkins; BodyMotion,
                           PlayerAnimator and Faces animate them exactly as they do players
    client/corrupted/      CorruptedMeshes (generated by tools/gen_corrupted.py, never edited by hand),
                           CorruptedModels (the animations), CorruptedRenderers (texture plus glow layer)
    client/combat/         CombatClient (left click swings, holding keeps swinging, right click guards, slower
                           mid-swing, mining off), CombatAnimator (full-body swings, guard and jolts on any
                           player; the first-person hands), CombatClips (every swing's keyframes)
  mixin/                 the few vanilla changes that need mixins
  test/                  game tests (run in CI, never in normal play)
tools/                   Python generators for art, models, lang lines and the city
docs/                    this file
```

Rule of thumb: `core` knows nothing about any one pathway. Anything pathway-specific is in its
`pathway/<id>` package, in its own items (the Seer's pendulum and coin flip) or in the lang file. Where
shared code must let a pathway react (a potion brewed at the bench), it offers a listener
(`Brewing.listen`) instead of naming the pathway.

## Start-up order

`Beyonder` (both sides):

1. Content classes are loaded (`TingenBlocks.init()`, `CityBlocks.init()`, `BeyonderItems.init()`,
   `BeyonderTab.init()`) so their entries join the registers, then the registers are handed to the mod bus.
2. Attachments and the server balance config are registered.
3. Pathways register their powers (`SeerPathway.init()`, `ApprenticePathway.init()` and the rest, in
   `Pathway` order): abilities into `Abilities`, passive event listeners, and the per-second hook. This runs on the client too, so the ability wheel can list them.
4. Server event listeners, loot and the network are registered.

`BeyonderClient` (client only) then adds keys, layers, screens, the HUD, sky and grading.

## Where state lives

| What | Where | Saved | Synced |
| --- | --- | --- | --- |
| Pathway, Sequence, Spirituality, digestion, loss of control | `BeyonderData` attachment | with the player, kept on death | `BeyonderSyncPayload` to the player and those tracking them |
| Spirit Vision open | `Beyonders` (in memory) | no | inside `BeyonderSyncPayload` |
| Character (name, background, look) | `CharacterData` attachment | yes, kept on death | `CharacterSyncPayload` |
| Character names taken | `CharacterNames` (world saved data) | yes | no |
| Equipment slots, drawn or not | `EquipmentData` attachment | yes; emptied on death unless keepInventory | `EquipStatePayload` |
| Ability bar (nine power ids) and the powers already offered to it | `AbilityBarData` attachment | yes, kept on death | `AbilityBarPayload` to the player |
| Stat experience, stamina, winded | `StatsData` attachment (bonuses as attribute modifiers saved with the player) | yes, kept on death | `StatsSyncPayload` to the player |
| Acting staleness, cooldowns, pending potion outcomes | in memory, per player | no | no |
| The city build in progress | `CityBuilder` (world saved data) | yes | no |
| Balance numbers | `serverconfig/beyonder-server.toml` | per world | NeoForge syncs it on join |
| Visual settings | `config/beyonder-client.toml` | per player | no |

Client code never reads server classes' state directly: packets land in `ClientInbox`, and client
code reads from there.

## The Beyonder rules

- **Pathways** (`Pathway`): an id, a colour, the English names of Sequences 9 to 0, the lowest
  Sequence that has a potion so far, and the Sequence at which Spirit Vision opens. Names shown in
  game come from the lang file (`pathway.beyonder.<id>.<n>`).
- **Potions** (`BeyonderPotionItem`): drinking calls `Beyonders.drinkPotion`. `Beyonders.judge`
  decides what kind of drink it is (awaken, advance, already passed, too far for a mortal, another
  pathway, a skipped Sequence). A potion vision plays on the client; the outcome lands at its climax.
  Advancing before the last potion is digested is a gamble (`Balance.rushedPotionRisk`); a better
  brew makes it safer.
- **Digestion** (`Acting`): each `Act` names a pathway and Sequence. Only a Beyonder of exactly that
  Sequence digests by it. The same act repeated soon after counts for less, unless it is a steady
  act (like observing with Spirit Vision). Pace and penalties are in `Balance`.
- **Spirituality**: the pool abilities spend (`Beyonders.trySpend`). It regenerates every second
  and grows with every Sequence.
- **Loss of control**: builds from rushed potions, mixed pathways and running dry; fades slowly; at
  100 the Beyonder is consumed (the `lost_control` damage type). Death clears it.
- **Abilities** (`Ability`): registered in `Abilities` in wheel order. `Abilities.use` checks the
  pathway and Sequence and the cooldown, then calls `perform`, which spends Spirituality with
  `spend` once the power is sure to go off. Cost and cooldown are scaled by the server config.
- **Passives**: ordinary event listeners a pathway registers, gated with `Beyonders.has(player, pathway, sequence)`.
- **Traits** (`Traits`): bodily changes as attribute bonuses (health, strength, speed, swimming, luck).
  A pathway lists the ones a player has now in `PathwayPowers.traits`; every second
  `Beyonders.secondTick` puts exactly those on (modifier id `beyonder:pathway`) and removes the rest, so
  they follow advancing, a new pathway, death and logins. A trait may depend on the moment (the
  Sleepless are stronger at night).
- **Characteristics** (`Characteristics`, `item/CharacteristicItem`): one item; the pathway and Sequence
  live in its custom data and the client tints it in the pathway's colour. A Beyonder who falls back
  Sequences (a monster freed by another player) sheds one for every Sequence lost, where they fell; The
  Gorged sometimes carries one. At an Apothecary Bench one stands in for its potion's main ingredient
  (the formula's first ingredient), used only when that ingredient is short.
- **Prayers** (`fog/Prayers`): a card's honorific name said in chat with at least two lit candles within
  four blocks is a prayer to that card (never shown in chat; a Beyonder spends Spirituality). Prayers wait
  in `FogRoles` (twelve a card) and are heard only above the gray fog, where the holder can answer
  (`/beyonder fog answer`) or bless (`/beyonder fog bless`).
- **Sealed Artifacts** (`SealedArtifacts`, `item/SealedArtifactItem`): each has a grade (0 never leaves
  its seal, 1 extremely dangerous, 2 dangerous, 3 mild). Worn ones go in the equipment's artifact slot
  (tag `beyonder:worn_artifacts`); every second `SealedArtifacts` tops up what they give and takes what
  they cost. Where they're found: `ARTIFACTS` in `tools/gen_loot.py`.
- **Dyed clothes**: every clothing item is in `minecraft:dyeable`, so vanilla's dye recipe colours it.
  `tools/gen_clothing.py` writes each texture's `_trim` (untinted) and `_dye` (grey cloth, tinted) layers;
  `ClothingLayer` and the `beyonder:dyed` item model override use them when a piece has a dye.
- **Skirts and dresses** (`ClothingItem.skirtRest`): a skirt is a ring of 14 real cloth panels, each an
  upper and a lower piece on damped springs (`client/SkirtCloth`, one per wearer, drawn by
  `client/SkirtLayer`). The wind of walking blows them back, turning swings them out, falling lifts them,
  neighbouring panels pull each other along, and the legs push clear whatever panel is in their way
  (`legNeed`: the leg's foot level with the hem, past the panel's far face). Textures: the 16x16
  `_skirt.png` written by `skirt_panels` in `tools/gen_clothing.py` (rows 0-5 the upper piece, 7-13 the
  lower, the hem at 12-13).
- **The dodge** (`Combat.dodge`, key Left Alt in `client/combat/DodgeKey`): a hop the way you're
  walking (back if still) for stamina, untouchable by blows from anything for a moment; one per
  `DODGE_EVERY` ticks.
- **Outbreaks** (`server/Outbreaks`): once a crimson night (config 'outbreaks') a breach opens on a city
  street near someone in Tingen and the Corrupted come out in waves (the last with a champion). Its
  creatures carry the tag `beyonder_outbreak` and are discarded if it closes unheld or the server
  restarts. Defenders (struck one, or close by at the end) are paid. Ops: `/beyonder outbreak`.
- **Emotes** (`core/Emote`): each emote picks a `Fidget` by bearing; `/emote` (or the emote wheel, H)
  sends `PlayerAnim.EMOTE` and clients play the fidget. A new emote: its fidgets in `anim/Fidget`, a
  face in `anim/Face.fidgetFace`, and a lang key `emote.beyonder.<id>`.
- **Guns** (`item/RevolverItem`): a gun's `Stats` (damage, fire and reload ticks, capacity, spread, kick,
  range) and hooks for what it loads (`load`), knockback and tooltips. The rifle (`item/RifleItem`)
  takes rifle cartridges; `Equipment.Kind` treats it as a long weapon (two hands, on the back).

Every number above can be tuned in `serverconfig/beyonder-server.toml` without a rebuild.

## Recipes

### Add a pathway

1. `core/Pathway.java`: add a constant with its id, colour, the ten Sequence names (9 first), the
   lowest Sequence implemented and the Sequence Spirit Vision opens at.
2. Lang (`assets/beyonder/lang/en_us.json`): `pathway.beyonder.<id>.9` … `.0`, and an acting hint
   `acting.beyonder.<id>.<n>` for every implemented Sequence (shown when it is reached).
3. Potions: in `BeyonderItems`, `potion("<name>_potion", Pathway.X, sequence, rarity)` for each
   implemented Sequence; an item model and texture (tools/gen_items32.py) and an `item.beyonder.<name>_potion` line.
4. Formulas: a `Formula` constant per potion (pathway, Sequence, smoke colour, the potion, ingredients)
   and its `formula("<name>_formula", Formula.X)` item (new formulas go at the end of `Formula`). Give the
   formula and its main ingredient themed sources: creature drops and wild finds in `server/BeyonderLoot`,
   chests in `tools/gen_loot.py` (vanilla structures through global loot modifiers, and Tingen's own
   chests and barrels), then run `python3 tools/gen_loot.py`. Archaeology tables give exactly one item,
   so finds there replace the vanilla one (`beyonder:replace`, `server/ReplaceLootModifier`) instead of
   being added beside it.
5. Powers: a package `pathway/<id>/` with a `<Id>Pathway` class like `ApprenticePathway`: its acts, its
   abilities registered in wheel order, its passives, its traits, its `PathwayPowers` (per-second upkeep, anything
   granted on reaching a Sequence), and `init()`, called from `Beyonder`'s constructor.
6. Run `python3 tools/check_lang.py`; add a game test for anything with rules of its own.

### Add an active ability

1. A class extending `Ability` in the pathway's package: `super(id, pathway, sequence, cost, cooldownTicks, castPose)`.
2. `perform(player, data)`: check what it needs (a target, a flame), `spend(player)` once it will go
   off, do it, and `Acting.perform(player, SOME_ACT)` if it is part of the role. Return true if it went off.
3. Register it in the pathway class, where its position decides its place on the wheel.
4. Give it a kind in `AbilityKind` (attack, defence or healing put it on the ability bar; unlisted means
   utility, on the wheel). Players who have it get it in their first empty bar slot.
5. Lang: `ability.beyonder.<id>`. A new casting pose needs a `PlayerAnim.CAST_*` value and a pose in `client/PlayerAnimator`.
6. Its icon: draw it in `tools/gen_power_icons.py` (14 x 14, one letter a pixel; the script refuses to run
   while a power has none) and run it. Until then the slot shows two letters of its name.

### Add an act (a way to digest)

`public static final Act X = Act.of("id", Pathway.SEER, 9, amount);` in the pathway class, then
`Acting.perform(player, X)` where it happens. Amounts are percent at Sequence 9 pace before the
pace factor; compare with the existing acts. Update the acting hint so players know.

### Add an item

1. Register it in `BeyonderItems` (and add it to `tabItems()`).
2. Model and texture: icons come from `tools/gen_items32.py`, 3D models from `tools/gen_models.py`.
3. Lang: `item.beyonder.<name>`, plus any `tooltip.beyonder.*` lines its tooltip uses.
4. If it goes in an equipment slot, add it to the slot's tag under `data/beyonder/tags/item/`.

Clothing: `tools/gen_clothing.py` draws the overlay and icon; register with `clothing(...)` in
`BeyonderItems` with its slot; tag it `clothing/<slot>`.

### Add a block

Hand-made: register in `TingenBlocks` (block, then its item), with blockstate, models, loot table and
`block.beyonder.<name>`. City set: add it to `tools/gen_city_blocks.py` (it writes everything but
the Java) and register it in `CityBlocks`. Doors and indoor furniture are in `tools/gen_furniture.py`
(same helpers). A `TingenFacingBlock.Kind` with a `seat` height can be sat on (`FogSeat.sit`).

### Add or change a city building

Buildings are Python: `tools/city/buildings.py` draws a volume facing north, `interiors.py` plans
the rooms. Lots are filled by `blocks.py`, landmarks by `specials.py`, the outer ring by `ring.py`.
`python3 tools/city/build_city.py` writes the city (`data/beyonder/city/tingen.bin`) and a
top-down preview; `/beyonder city build` places it. `python3 tools/city/export_buildings.py`
writes one of each building as a structure for `/beyonder build <name>`; CI runs both.

### Add or change a visual effect

Effects are composed on the client from Beyonder's own sprites (`tools/gen_particles.py` draws them;
`content/BeyonderParticles` registers one particle type per sprite family).

1. Server side: `Vfx.of(player, Vfx.Kind.X, at, dir)` (the player's pathway colour and Sequence
   strength), or `Vfx.play(level, kind, at, dir, colour, power)`. Travelling effects use `Vfx.lineOf`/`Vfx.line`.
   Never `sendParticles` for a power.
2. A new kind: add it to `Vfx.Kind`, then a method in `client/vfx/VfxClient` built from `Fx` pieces:
   `Fx.of(Fx.GLOW).at(p).color(c).size(from, to).life(ticks).spawn()`. Light glows by default; `solid()`
   for smoke, paper and leaves; `streak`, `plane` for sparks, rings and circles; `key()` for pieces that
   must show even on the lowest particle setting.
3. Keep the first Sequences modest: scale counts and sizes by `power` (0.6 at Sequence 9).
4. Every ability already casts a magic circle (`Abilities.use`). The VFX check workflow photographs
   every kind; add the new one to `client/VfxShots`.
5. Under an Iris shader pack light pieces can't be additive (Iris draws particles with the pack's
   `gbuffers_textured_lit`, blending by alpha). Beyonder Shaders recognises them by their light value:
   full block and sky light is light (faded in gamma, past Iris's alpha cut), full block light with sky
   light 14 (`solid().bright()`: cards, paper) is a solid thing shown unshaded. See `shaderpack/shaders/lib/lit.fsh.glsl`.

### Change or add one of the Corrupted

Their shapes are in `tools/corrupted/models.py` (parts, pivots, rotations; cubes, cards and blobs with a
material and decals), their painting in `tools/corrupted/paint.py` (material ramps and patterns, the
decals for faces and eyes). `python3 tools/gen_corrupted.py --preview` writes the textures, the glow
sheets and `client/corrupted/CorruptedMeshes.java`, and renders every model to `/tmp/corrupted_preview`
to look at before starting the game. A part the animations move (`CorruptedModels`) must keep its name.
A new kind also needs a class in `corrupted/`, a line in `Corrupted` and `CorruptedRenderers`, a loot
table, a spawn egg model, lang lines (name, `.lore`, egg) and, if it spawns by itself, an entry in the
biome modifier (`biome_modifier/corrupted.json`). Where they may appear is `server/SpawnRules`: freely in
biomes tagged `#beyonder:corrupted_grounds` (put the forest map's biome in
`data/beyonder/tags/worldgen/biome/corrupted_grounds.json`), in the city only on crimson nights, nowhere
else; vanilla's own spawning is off (`biome_modifier/no_vanilla_spawns.json` and the same class).

### Change or add a weapon's moveset

A moveset (`combat/Movesets`) is a list of attacks: the hitbox shape (`FORWARD_BOX`, `HORIZONTAL_PLANE`,
`VERTICAL_PLANE`), the arc in degrees, when in the swing it lands (`upswing`), a damage multiplier,
extra reach, the animation (`Clip`) and its sound; plus reach, one- or two-handed, speed while swinging,
stamina share, how much the guard stops and the parry window. `Movesets.category` picks one per item. A
swing's length is the wielder's attack speed (so the item's attack speed attribute sets it). A new
animation is a `Clip` name plus its keyframes in `client/combat/CombatClips` (third person and first
person, authored right-handed, the blow at t = 0.5). The Combat check (below) photographs every
moveset; run it after changing one. New period weapons are `item/MeleeWeaponItem`s, their models in
`tools/gen_models.py`.

### Change the body animations or add a bearing

Everything is in `anim/`, which never touches game classes: `BodyAnimator` builds a `Pose` from a
`Motion.State` and a `Bearing` (rest pose, gaits, fidgets and weapon manner live in `Bearing`; gestures
in `Fidget`, authored by where the hand reaches). On the client, `client/BodyMotion` reads each player
into their `Motion` every tick and works out the frame's pose before they're drawn; `PlayerAnimator`
lays it under the weapon layers, and `mixin/PlayerRendererMixin` applies the root sway and lean.
`tools/anim/AnimHarness.java` runs the same code on scripted scenarios (walk, sprint, jump, swim, climb,
ride, weapons...) for every bearing and `tools/anim/render.py` draws them as GIFs and sheets, without
starting the game (see the file's header for the two commands). Faces: `anim/Face` works out a small code each tick (eyes, gaze, brows,
mouth, flush, glow) from the body's state and what `client/Faces` tells it (fight, cast, Spirit Vision,
water, health, chat, voice levels from `voice/BeyonderVoicePlugin`, which Simple Voice Chat loads by its
annotation); `CharacterSkins` keeps each built skin with a map of which part drew each pixel and paints
the code's face on a copy (`anim/FacePainter`), caching the variants. `tools/anim/faces.py` draws every
face on sample characters without the game. A new bearing is a `Bearing` constant,
a `Slot.BEARING` option in `core/Appearance` (options are stored by index: add at the end) and its lang
lines (`appearance.beyonder.bearing.N`, `screen.beyonder.bearing.hint.N`). The Animation check (below)
photographs them in the game.

### Add a message or any text

Never `Component.literal` for words a player reads. Use `Component.translatable("message.beyonder.x", args...)`
(or `I18n.get` in client-only drawing code) and add the English line to `en_us.json`.
Key families: `message`, `tooltip`, `screen`, `hud`, `command`, `ability`, `pathway`, `acting`,
`quality`, `slot`, `appearance`, `background`. `tools/check_lang.py` fails the build if a key is missing.

## Tests and CI

- **Build** (every push): checks the lang file and the shaders, generates the city and the building
  structures, builds the jar. Pushes to `main` publish a pre-release the launcher pack points at.
- **Smoke** (pushes to `main`, or by hand): starts a dedicated server, runs the game tests
  (`test/`), and starts the client to the title screen. Started by hand it also plays the scripted
  self-test (`client/SelfTest`) and publishes screenshots to the `screens` branch.
- **City** (by hand): builds Tingen on a server and tours it (`client/CityShots`), screenshots to `city-screens`.
- **VFX check** (by hand, or a push to `vfx-check`): plays every effect on a stage (`client/VfxShots`),
  plain and with Beyonder Shaders; animated strips and contact sheets to `vfx-screens-<branch>`.
- **GUI scale check** (by hand, or a push to `gui-check`): photographs every Beyonder screen (creator,
  HUD, each Tab menu page, inventory, wheel, brewing, title, loading, options) at six window sizes and GUI
  scales, from a 1920 x 1080 GUI down to 320 x 240 (`client/GuiShots`); one sheet per screen to
  `gui-screens-<branch>`. Run it after changing any screen's layout.
- **Corrupted check** (by hand, or a push to `corrupted-check`): each of the Corrupted on a lantern-lit
  stage, by night (still, walking, swinging, its skill), by day and from behind, then all in a row
  (`client/CorruptedShots`); one sheet per kind to `corrupted-screens-<branch>`. Run it after changing
  their models, textures or animations.
- **Combat check** (by hand, or a push to `combat-check`): a stand-in duellist swings every moveset
  (front three-quarter at wind-up, blow and follow-through; the side at the blow), guards and parries,
  then each weapon in first person, then the six period weapons side by side (`client/CombatShots`);
  frames to `combat-screens-<branch>`.
- **Animation check** (by hand, or a push to `anim-check`): five stand-ins, one per bearing, told
  what they're doing (standing and fidgeting, walking, running, sneaking, backing off, side-stepping,
  jumping, carrying lights, eating, flinching, looking about), then fighting with weapons drawn (stance,
  guard, a swing), front three-quarter and side; then the creator's live preview (`client/AnimShots`);
  frames to `anim-screens-<branch>`. Run it after changing `anim/`.
- Game tests use `TestPlayers.quiet(...)`: a server player whose connection swallows packets, so
  rules that message or sync can run without a client.

Before pushing: `python3 tools/check_lang.py` and `python3 tools/tidy_imports.py`.

## Conventions

- Player-facing English is plain and in-world; no exclamation-mark spam, no jargon.
- Save-data ids (registry names, attachment fields, pathway and ability ids) never change once
  released; rename what players see in the lang file instead.
- Everything art-related is original and generated by the tools, so it can be re-tuned.
