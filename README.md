# Beyonder (mod)

The NeoForge 1.21.1 mod behind **Beyonder**, a Lord of the Mysteries inspired MMORPG for Minecraft.
It reaches players through the [Beyonder Launcher](https://github.com/N252g2/BeyonderLauncher) pack.
How the code is organised, and how to add pathways, abilities, items, blocks and buildings:
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## What's in it

**Tingen.** A generated Victorian city of about 900 × 900 blocks: terraces, shops and pubs, tenements,
Golden Indus townhouses, the docks, mills, universities, the cathedral of the Evernight Goddess and the
Nighthawks' hall below it, cemeteries, sewers, gaslit streets with their names on signs, and an outer
ring of brickfields, wharves, the asylum and the gaol. Houses have halls, stairs and furnished rooms.
An op builds it once with `/beyonder city build` (a few minutes; `/beyonder city status` shows progress);
spawn moves to the cathedral plaza and monsters don't spawn in its streets. 56 original blocks.

**Becoming a Beyonder.** Drink a Sequence 9 potion to join a pathway: all 22 pathways go to Sequence 8,
and the Seer's to Sequence 7 (Seer, Clown, Magician). Digest each potion by acting out its role; advancing before it is digested, skipping a
Sequence or mixing pathways builds loss of control, and at 100% you are consumed. Spirituality powers
everything and grows with each Sequence.

**Death and corruption.** Every Beyonder has one trial life. Die again, or lose control at any time, and
you rise where you fell as a monster: bigger and stronger, kin to every hostile creature, unable to drink
potions, brew or trade, until another player brings you down and you are human again, two Sequences
lower on your pathway (never past Sequence 9). Monsters earn corruption by surviving and hunting, through five ranks
(Tainted, Defiled, Twisted, Abomination, Calamity); each makes the monster stronger and leaves a gift that
stays for good, even as a human. Trial lives come back only when an admin sends a life wave
(`/beyonder lifewave`).

- Seer: Spirit Vision (V), the Spirit Pendulum, coin divination, tarot spreads and dream divination.
- Clown: Card Throw; acrobatics soften falls.
- Magician: Air Bullet, Flame Jump; a paper figurine takes heavy blows for you.
- The other 21 pathways: a power at Sequence 9 and another at Sequence 8 each (Door Opening and Flash
  Trick, Pilfer and Silver Tongue, Ground Smash, Jurisdiction, Tame Beast, Bloodlust and the rest).
- **Ability bar** (survival and adventure): there is no item hotbar. The number keys **1 to 9** fire the
  attack, defence and healing powers in the bar's nine slots, arranged by dragging on the Tab menu's
  *Powers* page; a new power drops into the first empty slot. What's in your hand comes from the
  **pouch** (the old hotbar row in the inventory) with the **mouse wheel**, shown in the hands panel left
  of the bar. Creative keeps the normal hotbar for building.
- **Ability wheel** for utility powers (moving, sensing, divining, stealing...): hold **G**, point,
  release (or press 1 to 8); **R** uses the chosen one. More than eight are spread over pages grouped by
  pathway: scroll or press the arrow keys to turn them.

**Potions are brewed.** Formulas come from monsters that fit each pathway and from old places (strongholds,
temples, fortresses, bastions, trial vaults); ingredients from the wild, from monsters and from archaeology.
Brewing at the Apothecary Bench is a short minigame (heat, timing, stability) that decides the potion's
quality, and a better brew is safer to drink early.

**Your character.** Name, look and background are chosen on first join; backgrounds give a start
(a formula, a revolver, a sword cane, coin). Names are unique on the server.

**Equipment.** Clothing worn under armour (or over it, by choice), a main weapon and a sidearm drawn
with **X** and swapped with **C**, an ammo pouch, accessories, a worn Sealed Artifact, and a potion
belt used with **Z**, **B**, **N**. Weapons only work drawn. Revolvers with silver rounds, longswords,
a sword cane, a crimson greatsword, a crescent staff, and the Death Knell.

**The look.** A muted colour grade, fog, a red moon and crimson nights (when the monsters are stronger
too), smog days, a watercolour Spirit Vision with halos that grow with a Beyonder's strength, losing
control you can see and hear (a heartbeat, red edges, a world that swims), a brass-and-glass HUD, and
Beyonder Shaders (our own Iris pack, Standard edition, with Voxy support for far-off terrain). A title screen of its own: a painted night over
Tingen under the red moon, in parallax layers (`tools/gen_title.py`) and always moving: rain showers,
lightning and thunder, rolling fog, crows, a watcher on the ridge with his coat in the wind, and a
cathedral clock that keeps real time. Loading screens of its own too: the night train to Tingen crossing a
viaduct over the river as the world rushes past (`tools/gen_loading.py`), with tips printed as cuttings
from the evening paper. Visual settings: *Mods > Beyonder > Config* or `config/beyonder-client.toml`.

**Trained stats.** Strength, Stamina, Fortitude and Agility grow by doing them, with no points to
spend: landing melee hits trains Strength (+0.2 melee damage a level), spending stamina trains Stamina
(+0.5 stamina a level), taking damage and living trains Fortitude (+0.5 health a level), and sprinting
trains Agility (a little faster sprinting a level; walking speed never changes). Level L takes 24 x L x L
experience, up to level 50. **Stamina** is a pool (20 to start) that every weapon swing draws on, more
for heavier weapons: fists 1, blades 2, staves 2.5, greatswords, axes and maces 4. It refills a quarter a
second after a second's rest; swing on empty and you are winded, attacking half as fast with a slow arm
until it is back to 30%. A slim bar over hunger shows it.

**Melee combat**, in the spirit of Better Combat. Every melee weapon (and bare fists) has its own
combo of distinct swings: horizontal slashes, overhead cuts, thrusts, lunges, cleaves, slams, reaps and a
full spin. A swing lands part-way through its animation and hits **everything its arc passes through**
(an oriented box turned with your look, cut to the swing's angle, never through walls), full damage on
the nearest and a share on the rest (Sweeping Edge raises the share). Hold the button to keep swinging;
you move slower mid-swing, heavier weapons more so. Two one-handed weapons (main weapon and sidearm)
alternate hands through the combo; two-handed weapons leave the sidearm alone. Swings pass through your
party, your company and your pets. Full-body animations (a twist of the torso, a lean, a step, the blade
turning in the hand) in third person, and the hands follow the swing in first person. Mining is off
while a melee weapon is drawn; sheathe it to dig. **Hold right click to guard**: blows from the front
are partly stopped at a cost in stamina, and a guard that runs out of stamina breaks (staggered, and no
guard for two seconds). **Raise it just as a blow arrives to parry**: no damage, the attacker is
staggered (slowed, and unable to land a blow or use a skill), and your next swing within a second and a
half does half again more. Six new period weapons, each with its own moveset: dagger, rapier (long
reach, a lunge, the widest parry window), cavalry sabre, war hammer (two-handed, knocks back), boar spear
(4.5 blocks of reach) and scythe (wide reaps, a spin). Sounds are original (`tools/gen_sounds.py`).
New players get a few hints in chat on guarding and parrying (the first times they draw a melee weapon,
when a blow they could have stopped lands, after their first parry and first broken guard).

**Bearings and body animation.** Every character has a **bearing**, the way they carry themselves,
picked in the character creator (with a live preview that stands, walks or runs) and changed any time on
the Tab menu's character page (click it; right click goes back): **Natural** (easy, arms loose, the
default), **Gentleman** (upright, a hand behind the back, a measured step; checks his pocket watch, tips
his hat), **Lady** (hands folded, a short gliding step; tucks her hair, smooths her skirts), **Dockhand**
(a rolling swagger, shoulders loose; cracks his knuckles, wipes his brow) and **Scholar** (stooped, hands
clasped behind, careful steps; rubs his chin, pushes up his spectacles). Players' bodies are animated
from scratch, in their bearing: breathing and the shift of weight while standing, a fidget now and then,
walking, slow walking, running and sprinting with a lean, walking backwards, side-stepping, turning on
the spot, sneaking, jumping, falling (arms flailing on a long drop) and a give at the knees on landing,
wading, treading water, swimming (a front crawl), crawling, climbing ladders hand over hand (turned to
face the rungs), riding (astride a horse, rowing a boat), gliding, sleeping, eating and drinking,
holding up a torch or a lantern, flinching when hurt, the dip of changing what's in hand, and the torso
following the gaze. Transitions ease from one to the next, and the first-person hands carry the stride,
breath and landings. Weapons follow the bearing too: the Gentleman fences side-on with his free hand
behind his back and draws with a salute, the Lady's cuts flow low and wide, the Dockhand brawls wide and
heavy with his free fist up, the Scholar keeps a tight, high, wary guard; stances, guards, swings and
first-person swings all change with it. The animations are original code (the FA Player Extension
resource pack was a reference for feel only). *Mods > Beyonder > Config* has a switch back to vanilla's.

**Faces.** Characters' faces move, redrawn pixel by pixel on their own skins: they blink (now and then
twice), glance about, look with their eyes at whoever comes near and lead a turn with them. Mouths move only
to talk: as people chat and, with Simple Voice Chat, as they speak, wider when they're loud; otherwise they
stay shut. Eyes and brows follow what the body does: a squeeze when hit or on a hard landing, wide eyes on a
long fall, eyes shut to drink or in a stretch, heavy lids under water or when winded, flushed cheeks after a
long sprint, worried brows when badly hurt, a fight look (the Gentleman stays composed, the Dockhand screws
his eyes up on the blow, the Scholar looks out of his depth), eyes that light up while casting or with Spirit
Vision, and sleep. Ladies and scholars sometimes rest with heavy lids, and fidgets have their own eyes and
brows. Monsters stare. The idea came from VividMotion; nothing of it is used. Switch: *Facial expressions* in the client config.

**Townsfolk.** Tingen's streets fill with passers-by around every player in the finished city: about 14
within 40 blocks by day, half that at dawn and dusk, a few late walkers at night, and nobody at all on a
crimson night. Each has a look of their own that suits the bearing they walk in, drawn and animated just
like a player's character (skin, faces, every gait). They stroll along the open streets and squares, now
and then stop in pairs to chat (taking turns to talk), carry lanterns after dark and hurry away from
monsters. Stop one with a right click and they'll say a word. Nobody can hurt them, and they are never
saved: they appear out of sight and slip away once nobody's near. Numbers in the server config
('townsfolk'); a spawn egg for builders.

**Tarot and dreams (Seer).** Nobody can see how far their potion has settled: there is no digestion bar,
percentage or notice anywhere (ops can still check with `/beyonder status`). To find out, find a Seer. A
Seer uses a Tarot Deck (three paper, an ink sac and a gold nugget) on another player, who accepts with a
click in chat; the Seer must stay close. The first card gives a rough sense of how far the potion has
settled (barely begun, taking root, about halfway, mostly settled, almost, complete), truer at lower
Sequences and always true once it's complete; the other two cards each bring a random gift (strength,
speed, resistance, haste, night vision, luck, a ward, regeneration, water breathing, extra hearts or fire
resistance) for 6, 8 or 10 minutes by the Seer's Sequence. Each player can have one reading a Minecraft
day, the cards never speak of the one who holds them (so Seers need each other), and a reading costs the
Seer Spirituality and counts as acting. A Seer who sleeps the night through wakes with a dream: tonight's
crimson moon, today's smog, or a place worth finding (a shipwreck, a stronghold, a woodland mansion, trial
chambers, buried treasure, a ruined portal or a village) with a spirit marker toward it.

**Above the gray fog.** Ops give players tarot cards (`/beyonder fog assign <player> <card>`, e.g. `fool`,
`justice`, `hanged_man`); one player per card, and The Fool is the host. A card holder rises by crouching and
walking four steps in a tight circle, counterclockwise: mist swirls up around them, the world greys and
narrows until it closes over their eyes, then parts to show a palace adrift on an endless sea of mist,
with a long bronze table and a high-backed chair for every card (The Fool's on a dais at the head, under a
great round window). Only the mind goes: the body stays where it stood, eyes closed, head bowed, and a
blow to it tears the mind straight back with a red jolt (and the blow lands). Up there everyone is a
veiled figure of mist and light (The Fool's darker), named only by their card; what is said there is
heard only there; nothing can be hurt or broken. Walk the circle clockwise (or `/beyonder fog leave`) to
wake back in your body. The Fool (or an op) can `/beyonder fog convene` every card holder at once (the
mist rises crimson-tinged for a summons) and `/beyonder fog dismiss` them. The mist is all particles
(`client/vfx/GrayFogMist`, every number in one block at the top); *Gray Fog mist* in the client config
thins or thickens it. `/beyonder fog list` shows the cards (who holds them, for ops).

**The Tab menu.** Tab opens Beyonder's menu in place of the player list: your **character** (the pathway's
ten Sequences as a skill tree, with digestion, each Sequence's powers, how to act out your own, and the
corruption track), your **stats** (each one's level, progress, bonus and how to train it), the **map** (Tingen's inked city plan with its streets, rivers, districts and landmarks
lettered on, and outside it the land you have seen, saved per server; you and your party marked),
**friends** (requests, who is online), your **party** (up to six, with health, a leader and party chat),
your **company** (a guild with a name, a tag, ranks and a message of the day, and company chat), the
**players** online, and a **guide** to the keys and commands. Minecraft's own menus and settings screens
take the same ink-and-brass look. Both have switches under *Mods > Beyonder > Config*. Every Beyonder
screen lays itself out for the GUI scale in use, down to the smallest (320 x 240) Minecraft allows.

**Spawning.** Nothing from vanilla appears by itself any more: no monsters, animals, villagers,
patrols, phantoms or traders (spawn eggs, spawners, `/summon` and breeding still work). The Corrupted
live in their own grounds (the forest map, once it's added; any biome in the
`#beyonder:corrupted_grounds` tag) and come into Tingen only on crimson-moon nights, a few at a time
(the chance and the cap are in the server config).

**The Corrupted.** What the potions left of people who lost themselves, roaming their grounds and, under
the crimson moon, the streets of Tingen. Original designs, built and painted by `tools/gen_corrupted.py`, with eyes,
lanterns and pits that glow in the dark:
- **Hollow Lamplighter**: a stilt-tall lamplighter with a lantern burning in its ribs and arms that reach
  too far. Look away and it steps out of the dark behind you.
- **Ossuary Hound**: a skinless hound wearing its bones outside. Runs in twos and threes, and pounces.
- **Flayed Penitent**: a hooded penitent in a robe of its own skin, every fold an eye. Its meat hook drags
  you in; its scythe opens wounds that keep **Bleeding** (half a heart at a time, faster the deeper).
- **Brood Matron**: a pale woman rooted in a mound of pitted pods. Her pods hatch **Broodlings** (six at
  most), and a burst of spores poisons and blinds anyone close.
- **The Gorged**: a hulking glutton whose belly is a mouth. It walks only under the crimson moon, under a
  boss bar, and its two-fisted slam hurts and throws back everything around it.
- **Carrion Kite**: crow wings, a long bare neck and a beaked skull. Flocks circle under the open sky and
  dive on you.
- **The Fitted**: a dressmaker's dummy on a three-legged stand, a pincushion head, scissors for a hand. It
  never moves while anyone is looking at it, and it's quick when no one is; its cuts pin you (slowness).
- **Cantor**: a choir singer with its eyes sewn shut and its jaw hanging to its chest. It keeps its
  distance and screams down a straight line: damage, a shove, and the world reeling.
- **Gloam Crawler**: a long crawling thing whose legs are human arms, found only deep underground (below
  y 40). It climbs walls and its bite poisons.
- **Mirror Widow**: a mourner whose face is a cracked mirror. Wound her and she may slip away, leaving
  pale reflections of herself that shatter at a touch and fade on their own.

They drop coins (the bigger ones silver and gold), and each has a spawn egg in the creative tabs.

**Coins.** Copper pence, silver soli and gold pounds (12 pence = 1 soli, 20 soli = 1 pound).

All art is original and generated by the scripts in `tools/`.

## Commands

| Command | Who | What |
| --- | --- | --- |
| `/beyonder status [player]` | anyone (others: ops) | pathway, Sequence, Spirituality, digestion, loss of control |
| `/beyonder set <players> <pathway> [sequence]` | ops | make players Beyonders, or `none` |
| `/beyonder digestion <players> <percent>` | ops | set digestion |
| `/beyonder spirituality <players> <amount>` | ops | set Spirituality |
| `/beyonder calm <players>` | ops | clear loss of control |
| `/beyonder lifewave` | ops | give every Beyonder their trial life back (offline players on next login) |
| `/beyonder purify <players>` | ops | turn monsters human again, losing no Sequences |
| `/beyonder corrupt <players>` | ops | turn players into monsters on the spot |
| `/beyonder corruption <players> <amount>` | ops | set corruption earned |
| `/beyonder character reset <player>` | ops | the player makes their character again |
| `/beyonder city build [x z [streetY]]` | ops | build Tingen (centred on 0, 0 by default) |
| `/beyonder city status`, `pause`, `resume` | status: anyone | watch or control the build |
| `/beyonder city goto <place>` | ops | go to a named place in Tingen |
| `/beyonder build <building>` | ops | place one of the city's buildings in front of you |
| `/beyonder stats [player]` | anyone (others: ops) | Strength, Stamina, Fortitude and Agility levels |
| `/beyonder stats set <players> <stat> <level>`, `/beyonder stats reset <players>` | ops | set a stat's level, or reset every stat |
| `/spiritmark <name>`, `/spiritmark clear` | anyone (client) | a spirit marker where you stand |
| `/friend add\|accept\|deny\|cancel\|remove <name>`, `/friend list` | anyone | friends (by account or character name, online or not) |
| `/party invite\|kick\|promote <player>`, `accept\|decline [leader]`, `leave`, `disband` | anyone | parties of up to six (they last while the server runs) |
| `/p <message>` | party members | party chat |
| `/company create <TAG> <name>`, `invite\|kick\|promote\|demote <player>`, `accept\|decline <company>`, `leave`, `disband`, `motd <text>` | anyone (ranks decide) | companies: officers invite and dismiss, the leader promotes and demotes |
| `/c <message>` | company members | company chat |

## Balance

Every number of the Beyonder rules (Spirituality, regeneration, digestion pace and repeats, loss of
control, ability costs and cooldowns, the stats' bonuses, training rates and highest level, stamina's
swing costs, regeneration and winding, and combat's guard cost, parry window, riposte and stagger) is in `serverconfig/beyonder-server.toml` in each world.

## Building and testing

Push to GitHub and Actions builds the jar; every push to `main` publishes a pre-release with the jar,
the shader pack and `release.json` (hashes) that the launcher pack points at. Locally: `./gradlew build`
(Java 21), `./gradlew runClient`, `./gradlew runGameTestServer`.

Before pushing: `python3 tools/check_lang.py` (every text key has an English line) and
`python3 tools/tidy_imports.py`. The smoke workflow runs the game tests on every push to `main`;
started by hand it also plays a scripted self-test and publishes screenshots to the `screens` branch.
The city workflow builds and tours Tingen and publishes to `city-screens`.

## Credits

The title screen's menu is set in IM FELL English by Igino Marini, under the SIL Open Font License 1.1
(`assets/beyonder/font/ofl_im_fell_english.txt`). The logo is lettered in Cinzel Decorative by Natanael
Gama (OFL); only the rendered image ships. All other art is original, drawn by the generators in `tools/`.
