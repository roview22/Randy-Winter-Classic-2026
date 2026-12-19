# RandyWinterClassic26 — Fabric mod for Minecraft Java 26.4.1

A mod for a **two-week multiplayer server event** (many players, around Dec 2026). It adds **charms**: power
items in the style of Hollow Knight's charms. Players craft charms into a permanent collection and equip them
into a limited notch budget. The strongest is the **Shrimp Charm** (Mythic), which makes the wearer a
"Viltrumite" from *Invincible*: flight, strength, toughness, speed. Balance matters, because many players compete.

## Versions
- Minecraft 26.4.1 · Java 25 · Fabric Loader 0.20.1 · Fabric API 0.170.0+26.4.1 (see gradle.properties).
- Loom 1.20-SNAPSHOT (plugin id `net.fabricmc.fabric-loom`) · Gradle 9.9.4 (wrapper).
- Mod id `randywinterclassic26`; package `org.roview.randywinterclassic26`. `RandyWinterClassic26.id("x")`
  makes `randywinterclassic26:x`.

## Rules (from the user; follow exactly)
- Minecraft 26.x is UNOBFUSCATED. Use Mojang's official names only
  (e.g. net.minecraft.world.level.block.Block). Never use Yarn or Intermediary
  names, and never add a `mappings` line to build.gradle.
- Gradle: use `implementation`/`compileOnly`, not `modImplementation`;
  the output task is `jar`, not `remapJar`.
- fabric.mod.json depends on "fabric-api", never "fabric".
- Your training data predates 26.4. Before using any vanilla or Fabric API
  class/method, verify it exists by searching the decompiled sources
  (run ./gradlew genSources if missing). Never guess signatures.
- Removed in 26.4: BlockEntityRendererRegistry, EntityRendererRegistry,
  ArgumentTypeRegistry, PoiHelper. Use the vanilla replacements / new client registry.
- src/main = common/server code. src/client = client-only code (renderers, screens, keybinds, client
  registries, datagen). Never reference client classes from src/main.
- Generate recipes, loot tables, models, blockstates, tags and lang files with datagen providers, never
  hand-written JSON. Run `./gradlew runDatagen` after changing providers.

## Workflow
- After every change run `./gradlew build` and fix all errors before saying you're done. The build also runs
  every server gametest (see Testing), so a passing build means the tests pass.
- Don't run `./gradlew runClient`: the user tests in-game themselves. `./gradlew runClientGameTest` is allowed
  (the user approved it on 2026-12-18). It opens a real game window, plays a scripted session and saves screenshots.
- Commit after each working feature, on `main`. End every commit message with a `Co-Authored-By:` line naming
  the Claude model that wrote it, e.g. `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- Commit messages are descriptive: the subject says what changed for players, and the body explains the design
  and lists the tests. See `git log` for the style.
- Keep the user's personal details (name, email) out of anything sent to outside services.
- Ask the user (AskUserQuestion) about game-design decisions: balance, recipes, how a feature should feel. Don't
  ask about implementation details; pick a sensible default and say so.
- The user rarely playtests and won't find edge cases. **The gametests are the safety net**: every new charm or
  power gets tests, including a control case (the same scenario with no charm) and edge cases (death, /kill,
  keepInventory, blocks in the way, respawn).

### Looking up vanilla and Fabric API code
- Vanilla sources (decompiled by Loom) are jars in the project:
  `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-common-<hash>/26.4.1/minecraft-common-<hash>-26.4.1-sources.jar`
  and the `minecraft-clientOnly-<hash>` equivalent. Unzip them into a scratch folder (e.g.
  `unzip -qo <jar> -d <scratch>/mc/common`) and grep. If missing, run `./gradlew genSources`.
- Fabric API ships no sources jars in the Gradle cache. Its class jars are in
  `~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/<module>/...`. Unzip one and use
  `javap -p -cp <dir> <class>` to read signatures.

## Map mods (Xaero's)
- **Xaero's Minimap and World Map are required** (versions in gradle.properties), on the server and every client.
  All Rights Reserved: link to the official downloads, never bundle or repackage them.
- The Map Charms work by giving Xaero's own "No Minimap / World Map / Radar / Waypoints / Cave Maps" effects to
  survival players who haven't unlocked that feature. Nothing compiles against Xaero.
- **Keep Xaero's "everyone tracks everyone" off** (its default) and add no party mods: shared positions bypass the
  radar lock and the Shroud Charm.
- Xaero's library only finishes loading on a dedicated server or client, so the test mod does it for the headless
  test server (`XaeroTestSetup`).
- After updating Xaero, run the client gametest and look at screenshots 10 to 13.

## Terminology
- They are **Charms**. Never say "Totem" or "Emblem" for mod items (old names).
  Vanilla's **Totem of Undying** keeps its name, and so do vanilla method names like
  `checkTotemDeathProtection`.
- Charm families are named **Basic X** (Uncommon) → **X** (Rare) → **Super X** (Epic). New families must follow
  this pattern. `Charm.family()` derives the family from the item id by stripping `basic_`/`super_`, so the ids
  must follow it too (`basic_strength_charm`, `strength_charm`, `super_strength_charm`).

## How charms work (user decisions; don't change without asking)
- **Charms are never items in survival.** Crafting a charm adds it to the player's permanent **collection**.
  Charms can't be dropped, traded or lost, and are kept through death and respawn.
- **Crafting happens in the Charms menu.** Click an uncrafted charm; if the inventory holds the ingredients
  (anywhere, any stacks) and the player owns any required lower-tier charm, it's crafted. There is no crafting
  table recipe and no workstation (a Charm Workstation block existed briefly; the user had it removed).
- **Each charm can be crafted only once.**
- **Upgrades** (X needs Basic X, Super X needs X) need the lower tier *in the collection*. It isn't used up:
  the player keeps both. Recipes don't put charms in the grid; required charms are a separate `requires` list.
- **Equipping:** in the Charms menu (key **K**; there is no inventory button, the user had it removed) click an owned
  charm to equip it or take it off.
- **Notches:** at most 9 charms equipped (`Charm.SLOTS`), sharing a budget of up to 9 notches (`Charm.NOTCHES`).
  - Cost by rarity (`CharmRarity`): Common 1, Uncommon 2, Rare 3, Epic 4, Legendary 6, Mythic 9. The Shrimp
    Charm fills all nine.
  - Players start with 1 notch. Clicking the next pip in the menu unlocks a notch by spending one item, in order:
    diamond, nautilus shell, sniffer egg, breeze rod, Totem of Undying, goat horn, echo shard, Enchanted Golden
    Apple (`Charm.UNLOCK_COSTS`). Unlocking is free in creative.
  - Only **one charm per family** can be equipped at a time.
- **Powers apply only while equipped**, never from holding the item.
- **The chest render** (`CharmLayer`) shows the rarest equipped charm on the player's chest; everyone sees it.
- **Charm items** still exist, for icons, names and tooltips, and in the COMBAT creative tab. If one appears as an
  item (creative, `/give`), right-clicking it adds it to the collection and uses it up. Dropped charm items and
  Shrimp Fragments (`RarityItem`) never despawn, can't be destroyed, are rescued from the void, render larger,
  hover, glow, and give off rarity-coloured particles.
- **Recipe costs follow rarity:**
  - Basic tier: early-game items.
  - Normal tier: mid-game items.
  - Super tier: boss or treasure items (Nether Star, Heart of the Sea, Heavy Core, Totem of Undying).
- **Flight:** survival flight is **revoked** each tick for any survival player who isn't wearing the Shrimp Charm
  (`ViltrumitePower`) or a working Icarus' Charm (`IcarusPower.canFly`). Any future flight power must be added to that
  check, or it will be cancelled.

## The charms (55, in menu order: `ModItems.CHARMS`)
| Charm | Rarity | What it does | Code |
|---|---|---|---|
| Growth | Common | Empty-hand right-click = infinite bone meal | GrowthPower |
| Quiver | Common | 25% chance a shot uses no arrow | CommonPowers, ProjectileWeaponItemMixin |
| Magnet | Common | Pulls items within 6 blocks | CommonPowers |
| Night Eye | Common | Night vision (doesn't touch real potion effects) | CommonPowers |
| Feather | Common | −50% fall damage (attribute) | ModItems |
| Gill | Common | +oxygen, faster underwater mining (attributes) | ModItems |
| Hearth | Common | Less hunger | PlayerCommonCharmsMixin |
| Lantern | Common | Moving light block around you (never replaces blocks; cleans up) | CommonPowers |
| Wisdom | Common | +25% XP | PlayerCommonCharmsMixin |
| Angler | Common | +2 Lure, +1 Luck | FishingRodItemMixin |
| Sprinter | Common | Sprinting costs less hunger | PlayerCommonCharmsMixin |
| Zoom | Common | Hold **C** to zoom 4x, scroll for 2x–6x | ZoomClient, CameraMixin, MouseHandlerMixin (client) |
| Remembrance | Common | A particle trail, seen only by you, to where you last died (same dimension) | DeathGuidePower, EndermanAndGuide (client) |
| Basic / – / Super Mining | Unc / Rare / Epic | Faster mining; Rare: any block fast + Silk Touch; Epic: insta-mine + Silk Touch | MiningPower, PlayerMiningMixin, ServerPlayerGameModeMixin |
| Basic / – / Super Luck | Unc / Rare / Epic | Fortune & Looting V / X / XX + Luck stat; self-dropping blocks not multiplied | LuckPower, ServerPlayerGameModeMixin, EnchantmentHelperMixin |
| Basic / – / Super Strength | Unc / Rare / Epic | Damage, knockback, sweeping (attributes) | ModItems |
| Basic / – / Super Resistance | Unc / Rare / Epic | −15/25/40% damage after armor; Super is fireproof | ResistancePower, LivingEntityMixin, EntityMixin |
| Basic / – / Super Health | Unc / Rare / Epic | +4/8/12 hearts; Rare/Epic regenerate | HealthPower |
| Basic / – / Super Map | Unc / Rare / Epic | Xaero's minimap; Rare adds the world map; Epic adds waypoints, cave maps and radar (mobs and players) | MapPower, EffectsInInventoryMixin (client) |
| Shroud | Rare | Hidden from other players' radar and locator bar | ModItems (attribute), XaeroRadarMixin (client) |
| Keepsake | Rare | Dying keeps inventory and experience, as with keepInventory; no limit | KeepsakeMixin, KeepsakeRespawnMixin |
| Reach | Epic | Triple block and attack reach | ModItems |
| Tiny / Giant | Rare | 1/8 size (+speed, half health and damage) / the Giant mob's size (speed and reach scale with it; +health, damage, step). One or the other; never grows into blocks | SizePower |
| Satiety | Uncommon | Never hungry; the hunger bar is hidden | SatietyPower, CharmHud (client) |
| Tide | Epic | Breathe and move freely in water; Strength II, Resistance II and fast swimming while in it | TidePower |
| Infinity | Epic | Endless XP (level shows as ∞); your own XP is set aside and returned on removal or death | InfinityPower, InfinityMixin |
| Veinminer | Rare | Sneak-mine an ore or log to take the vein or tree (64) | VeinminerPower |
| Ender Chest | Uncommon | Button on the inventory opens your ender chest | EnderChestPower, InventoryExtras (client) |
| Basic / – / Super Satchel | Unc / Rare / Epic | 18 / 36 / 54 extra slots beside the inventory; take pickup overflow and shift-clicks; spill when taken off or on death | SatchelPower, SatchelSlot, InventoryMenuMixin, SatchelPanel (client) |
| Double Jump | Uncommon | One extra jump in mid-air that restarts the fall; the next press opens an elytra. Internal id is still `wings_charm` | DoubleJumpPower, LocalPlayerMixin (client) |
| Double Double Jump | Rare | Three extra jumps; requires Double Jump, and only one of the two is worn (special-cased in `Charm.family`) | DoubleJumpPower |
| Snowstorm | Uncommon | Snowballs damage, slow, freeze | ProjectilePowers, SnowballMixin, ThrowableBallProjectileMixin |
| Homing | Epic | Arrows/tridents curve to targets | ProjectilePowers, AbstractArrowMixin |
| Explosive Arrow | Epic | Full-draw bow / crossbow shots explode (no block damage by default) | ProjectilePowers, AbstractArrowMixin |
| Phoenix | Legendary | Cheats death (before a held Totem of Undying): full health, 8 s Strength and Speed, 8-block burst (6 hearts, fire, knockback); 5 min recharge | PhoenixPower, Cooldowns, LivingEntityMixin, ClientPacketListenerMixin |
| One Shot | Legendary | Key **R**: charge, then a half-second 64-block chest beam that kills in one hit (Phoenix and Totem of Undying still save; a Viltrumite loses 70 hearts) and erases a 3x3 tunnel of everything breakable, with contents, no drops (items already lying on the ground are spared); 60 s cooldown. Internal names are still `heartbeam` | HeartbeamPower, Cooldowns, HeartbeamClient, BeamPayload, FireBeamPayload |
| The Rival | Legendary | Speedster: hold Sprint through 3 gears to 70 b/s, up walls and over water/lava; **H** Flashtime (6 s, 24 blocks, 30 s cooldown); hold **J** to phase through walls (3 s); quick healing, no fall damage or hunger, normal health | RivalPower, RivalClient, ServerLevelMixin, ClientLevelMixin, PlayerPhaseMixin |
| Enderman | Legendary | Key **N**: teleport to the block you look at, up to 128; 0.5 s cooldown; never through a ceiling | EndermanPower, Cooldowns, EndermanAndGuide (client) |
| Icarus' | Legendary | Creative-style flight with no time limit; wings fail above y=200 (just over the clouds), then real fall damage; they mend after 30 s on the ground | IcarusPower, PlayerFallMixin, IcarusWingsLayer |
| Shrimp | Mythic | Viltrumite at full power: punches 40, 100 hearts, ignores 90% of damage (not Legendaries or other Viltrumites), fast healing, fireproof, no hunger or air. Superman flight: hover; hold Sprint through 3 gears to hypersonic (100 b/s), tunnelling through **anything breakable**, as One Shot does (not fluids; chest contents spill). **I** slam, **V** grab/throw, hold attack (empty hand) for a charged punch | ViltrumitePower, ViltrumiteFlight, ViltrumiteCombat, ViltrumiteMoves, ClientViltrumiteFlight, ViltrumiteClient, SupermanPose |

Tuning numbers are `public static final` constants at the top of each power class. Keep them easy to find and change.

**Command:** `/charms unlockall [players]` (needs the `/give` permission level) fills the collection and all notches,
for testing.

**Gamerules:** `randywinterclassic26:one_shot_griefing` (default true: the beam destroys blocks and objects),
`randywinterclassic26:viltrumite_griefing` (default true: Shrimp flight and impacts break
terrain) and `randywinterclassic26:explosive_arrow_griefing` (default false).

**Shrimp Fragments** (`charm/ShrimpFragments`): head, shell, legs, tail. **Never items in play**; each is a permanent
per-player unlock (the registered items only supply names and icons), shown at the bottom of the Charms menu. Everyone
who damaged a boss gets its fragment when it dies, once per player (exploding beds and anchors count for whoever used them): Ender Dragon = head, Wither = shell, Warden =
legs, Elder Guardian = tail. Offline damagers get theirs on return. **The Shrimp Charm recipe has no items:** all four
fragments plus every Legendary charm (datagen adds new Legendaries).

**Advancements** (`CharmAdvancements`, datagen `ModAdvancementProvider`): one per charm, one for a first fragment, one
for every charm. Criteria are `impossible`; code awards them on learn, on fragment grant and on join.

## Open items (on hold until the user decides)
- **Legendaries:** more Legendary charms are planned. Notes disagree on whether 3 or 4 remain; ask the user.
  The Shrimp Charm requires all of them.
- **Rejected alternative:** a Dragon Egg Shrimp recipe was once suggested, so only one could exist on the server.
- **Placeholder metadata:** `fabric.mod.json` still has the template description, authors and contact. Leave it
  unless asked.

## Code map
**Entry points:** `RandyWinterClassic26` (main; init order: ModItems, CharmRecipe, Charm, then each power's
`init()`), `client/RandyWinterClassic26Client`, and `client/RandyWinterClassic26DataGenerator` (datagen
entrypoint, in src/client).

**src/main**
- `charm/Charm` holds all charm state, using Fabric data attachments on the player:
  - `UNLOCKED_NOTCHES` (int, synced to the owner only).
  - `COLLECTION` (List<Item>, owner only).
  - `EQUIPPED` (List<Item>, synced to everyone, for the chest render).
  - All three are persistent and `copyOnDeath`.
  - API: `collection/owns/learn/forget`, `equipped/isWearing/displayed`,
    `checkEquip → EquipResult {OK, NOT_OWNED, ALREADY_EQUIPPED, SAME_FAMILY, NO_NOTCHES, FULL}`,
    `canEquip/equip/unequip/toggle`, `capacity/nextUnlockCost/tryUnlockNotch/cost/usedNotches`, `family`,
    `isTreasure`.
  - A server tick runs `enforceLoadout`: it takes off equipped charms that aren't owned, duplicate a family or go
    over budget; they stay in the collection. It then diffs and applies attribute modifiers (ids suffixed
    `_charm`; transient).
- `charm/CharmItem`: rarity, `wornModifiers` (deliberately *not* the vanilla attribute component, so holding
  it gives nothing), perk tooltip keys (keys ending `.hint` render dark grey), and `use()`, which learns the charm.
- `charm/CharmRarity` (colour + notches), `charm/RarityItem` (marker interface for treasure items).
- `charm/CharmMenu`: the Charms menu. It has **no slots**. Button `UNLOCK_BUTTON = 0` unlocks a notch;
  `toggleButton(i) = 100 + i` (i = index into `ModItems.CHARMS`) crafts the charm if unowned, otherwise toggles
  it. It overrides `broadcastChanges` to also sync `player.inventoryMenu`: the server only syncs the open menu's
  slots, so without this the client's inventory goes stale while the menu is open.
- `recipe/CharmRecipe`: custom recipe type and serializer `randywinterclassic26:charm`.
  - Fields: `ShapedRecipePattern pattern`, `Item result`, `List<Item> requires`.
  - Behaviour: `isSpecial()=true` and `NOT_PLACEABLE`, so it stays out of the vanilla recipe book. The vanilla
    crafting table never uses it.
  - `findIngredients(inventory)` maps each pattern cell to an inventory slot, or `EMPTY_CELL`/`MISSING`; the most
    specific ingredients choose first. It's shared by server and client.
  - Other methods: `canCraft(player)`, `craft(ServerPlayer)` (takes the items, then learns the charm, plays sounds
    and shows an overlay message), `missingCharm`, `forCharm(server, item)`, `all(server)`.
  - Every recipe is sent to clients in `CharmRecipesPayload` on join and on datapack reload, because vanilla only
    syncs recipe-book recipes.
- `item/ModItems`: every item, `CHARMS` (menu order), and the `Stats` helper (modifier ids
  `<charm>_<name>`). The Shrimp Charm's stats are in `viltrumiteAttributes()`.
- `power/*`: one class per power (see the table). `CharmTools` builds the "virtual tool" that block drops are
  computed with, so charms add Silk Touch or Fortune without touching the real tool.
- `mixin/*` (registered in `randywinterclassic26.mixins.json`) and `command/CharmsCommand`, `network/*` payloads (`ViltrumiteMovePayload`, `BeamPayload`,
  `FireBeamPayload`, `DoubleJumpPayload`, `ImpactPayload`, `SmashBlocksPayload`, `OpenCharmsPayload`,
  `CharmRecipesPayload`).

**src/client**
- `charms/CharmScreen` (layout constants at the top: 176 wide, equipped row y=18, pips y=40, "Collection: n/55"
  label y=53, collection grid y=64 with 9 columns; the Shrimp Charm is not in the grid but at the end of the bottom row,
  after the four fragments):
  - Unowned charms are greyed out, equipped ones get a gold frame, and hovered charms get a white highlight.
  - The tooltip ends with an action line: click to craft, missing ingredients, needs X, click to equip, click to
    take off, or the reason it won't fit.
  - A recipe panel beside the window shows the 3×3 grid, with missing ingredients tinted red and tag ingredients
    cycling every second.
  - **Only left clicks act.**
- `charms/CharmsClient` registers the screen and the **K** keybind. `charms/CharmRecipesClient` holds the synced recipes.
- `render/CharmLayer` (chest render), `render/DroppedCharmEffects`, `beam/HeartbeamClient` (key **R**,
  particles drawn locally, `FIRST_PERSON_GAP` keeps them out of your own face), `hud/CooldownHud` (bottom-right timers for worn Phoenix and One Shot),
  `flight/*`, and `mixin/*` (`randywinterclassic26.client.mixins.json`; `AbstractContainerScreenAccessor`
  exposes leftPos/topPos).
- `datagen/`: `ModRecipeProvider` (charm recipes via `this.charm(item)` → `CharmRecipeBuilder`, with
  `pattern/define(char, item or tag)/requires(charm)/save`; output `data/randywinterclassic26/recipe/charm/<id>.json`),
  `ModModelProvider` (flat item models), and `ModEnglishLangProvider` (all text: item names, tooltips, perks, GUI strings, keybinds).

**Resources:** custom textures in `src/main/resources/assets/randywinterclassic26/textures/` (item: every charm and
fragment has its own 16x16 art, `item/<id>.png`, never a vanilla texture; gui sprite: `container/slot/charm`). Generated output goes to `src/main/generated` and is committed. If a provider stops
producing a file, delete `src/main/generated` before `runDatagen` so stale files don't linger.

**Adding a charm (checklist):**
1. Register it in `ModItems` (rarity, Stats, perk keys).
2. Add it to `ModItems.CHARMS` in the right place (the collection grid is 9 per row).
3. Write the power code and mixins if needed.
4. Draw its icon (16x16, dark outline; families share a motif, Super tiers sparkle), add a model in ModModelProvider, a name and perk text in ModEnglishLangProvider, and a recipe in
   ModRecipeProvider.
5. Run `runDatagen`.
6. Add gametests.
7. Check the gametest that expects every charm to have a recipe
   (`CraftingTests.charmsCantBeMadeAtACraftingTable`) and the collection count in the client test.

## Testing
- **Server gametests** live in `src/gametest`, a separate source set and test mod `randywinterclassic26-test`
  (`src/gametest/resources/fabric.mod.json` lists every test class as a `fabric-gametest` entrypoint, so add
  new classes there).
  - `./gradlew build` runs them (Loom hooks `runGameTest` into `check`), as does `./gradlew runGameTest`.
  - There are 134 tests, in Notch, Crafting, DoubleJump, Map, Combat, CommonCharm, EdgeCase, MiningAndLoot, Movement, Icarus, Viltrumite, Rival, Projectile, OneShot, Boss, Keepsake, UtilityCharm, Size, EndermanAndGuide,
    Treasure, Audit (edge cases: relog, respawn, adventure, teams, logging out mid-power) and Sweep (every charm
    through relog/respawn/removal; random-click duplication checks) classes.
  - Look for "All N required tests passed" or "failed at" in the output.
- **`TestSupport`** helpers:
  - `survivalPlayer(helper)` and `player(helper, mode, pos)`: real fake players joined through `placeNewPlayer`
    with an EmbeddedChannel. They must get `ServerboundPlayerLoadedPacket`, or they're invulnerable.
  - `face(player, yaw)`: sets the head rotation too; aiming uses the head.
  - `equip(player, charms...)`: unlocks all notches, learns and equips each charm, and throws if one won't fit.
  - `rejoin(helper, player)`: a relog (leave, save, load into a new player object).
  - Also `unequipAll`, `remove(player)` (always call it at the end), `floor`, and `abs`.
- **Test environments** (`src/gametest/resources/data/randywinterclassic26-test/test_environment/`):
  `isolated` (for tests whose projectiles could hit a neighbouring test), `keep_inventory`, `arrow_griefing`,
  and `alone_<test name>` (a batch of one, for One Shot and Phoenix tests: their range reaches neighbouring tests).
  Structure `long_range` (9×6×24 stone floor) for homing tests.
- **Client gametest** `test/client/CharmsClientTest`, run with `./gradlew runClientGameTest`. It is not part of
  build. It opens a window and runs a session:
  - plain inventory; K opens the menu; unlock a notch by clicking its pip; click to equip; craft Basic Strength by
    clicking it with ingredients;
  - hover for the recipe preview; full loadout; cooldown HUD; third-person chest render; Heartbeam (charging, first
    person, third person); double and double double jumps; map charms (locked, minimap, world map) and the radar Shroud check; zoom and scroll; The Rival's running, Flashtime and phasing; Icarus flight; Viltrumite gears, tunnelling and slam; dropped-charm effects.
  - Screenshots go to `build/run/clientGameTest/screenshots/`. **A later `runGameTest` or `build` wipes them**, so
    copy them out first. Look at them: they've caught real bugs. Zoom in with ImageMagick (`magick`) when
    details are small.

## 26.4 API facts learned the hard way (verify anyway)
**Entities, damage and players**
- Entity types are `net.minecraft.world.entity.EntityTypes.X` (not `EntityType.X`).
- LivingEntity i-frames use `damageCooldownTime` (not `invulnerableTime`). Wait ~25 ticks between hits in tests.
- Food exhaustion carries over between measurements; use a fresh player per measurement.
- `PlayerList.respawn(ServerPlayer, boolean keepAllPlayerData, Entity.RemovalReason)` returns the *new* player.

- A respawned `ServerPlayer` takes the old entity id, and `Entity.equals` compares ids: a map keyed by the
  player silently treats the new one as the old.
- Fabric copies attachments to a respawned player in `ServerPlayerEvents.AFTER_RESPAWN` (default phase). A
  listener that reads them there must register in a later phase, or it works only when mod load order happens to.
- Survival players are grounded on login (`flying` cleared); see `ViltrumitePower.FLYING`.
- Charm attribute modifiers are **permanent** (saved), so max health is back before health loads on relog.

**Items and blocks**
- `Items.LIGHTNING_ROD` (and other copper items) is a `WeatheringCopperCollection<Item>`: use
  `.weathering().unaffected()`.
- `FlowingFluid.getSource()` takes no arguments. Block sound sets are `BlockSoundSets.STONE` (a ResourceKey).

**Menus, screens and input**
- `ContainerInput` replaces `ClickType`. `Slot` constructors take a `Slot.Section`.
- Left mouse button is `InputConstants.MOUSE_BUTTON_LEFT = 1` (**not 0**); `MouseButtonEvent.isLeftMouse()`.
- A container screen's slot groups hit-test as one rectangle around all their slots (armor + offhand covers x 8-93).
  A widget added inside one never gets clicks (Fabric appends it after them), so keep
  inventory buttons clear of them, and click them for real in the client test.
- Screen drawing goes through `GuiGraphicsExtractor`: `item`, `blitSprite(GuiPipeline.TEXTURED, ...)`, `fill`,
  `text`, and `nextStratum()` to draw above items. Screen methods are `extractBackground`/`extractLabels`.
- Container screens find the hovered slot via `SlotWidget`s (`getHoveredSlot()`).
- `ServerPlayer` ticks `containerMenu.broadcastChanges()` only, not `inventoryMenu` (see CharmMenu).
- Client: `ClientPacketListener.handleContainerSetSlot` applies container-id-0 packets to the inventory whatever
  menu is open.

**Recipes**
- `RecipeSerializer` is a record `(MapCodec, StreamCodec)`.
- `ShapedRecipePattern`: `MAP_CODEC`, `STREAM_CODEC`, `of(Map, List)`, `ingredients()` returns
  `List<Optional<Ingredient>>`, plus `width()`/`height()`.
- `Ingredient.items()` returns `Stream<Holder<Item>>`.
- `RecipeManager.getRecipeFor(type, input, level)`.

**Fabric events and codecs**
- `ServerPlayConnectionEvents.JOIN (handler, sender, server)`.
- `ServerLifecycleEvents.END_DATA_PACK_RELOAD (server, resources, success)`.
- Item list stream codec: `ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list())`.
