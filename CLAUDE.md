# RandyWinterClassic26 — Fabric mod for Minecraft Java 26.4.1

A mod for a **two-week multiplayer server event** (many players, around Dec 2026). It adds **charms**: power
items in the style of Hollow Knight's charms. Players craft charms into a permanent collection and equip them
into a limited notch budget. The strongest is the **Shrimp Charm** (Mythic), which makes the wearer a
"Viltrumite" from *Invincible*: flight, strength, toughness, speed. Balance matters, because many players compete.

## Contents
Status · Versions · Rules · Working with this user · Workflow · Terminology · How charms work ·
The charms · Numbers · Recipes · Keys, commands, gamerules · Shrimp Fragments and advancements · Map mods ·
Deploying · Known issues and open items · Design history · Code map · Saved data and networking ·
Adding a charm · Testing · 26.4 API facts

## Status (2026-12-24)
- Version 1.3.1 (user requests): no totem for the Viltrumite; the fall is now a 35 s show (`/charms viltrumite preview`); Pure Shrimp has an ordinary body, no music, and needs only fragments; One Shot charges 1 s and recoils; Phoenix 90 s; no Shroud with Legendary/Mythic. 231 server tests passed 12 runs in a row. **The show, gong, title text, charge animation and recoil are unseen and unheard in a real client.**
- Version 1.3.0 (user requests): **one Viltrumite** (see "The Viltrumite" under How charms work) and new commands `/charms add all|<charm> [players]`, `/charms remove all|<charm> <players>` (replacing `unlockall`/`removeall`). 227 server tests passed 10 runs in a row. **The boss bar, the fall show, the confirm click, the key sharing and the HUD are unseen in a real client.** Client gametests not run.
- Version 1.2.0 (user requests): **notch items are spent in any order** (attachment `notch_items`; each locked notch in the menu shows an unused item; old saves count as the old order; button `CharmMenu.unlockButton(i)`, i = index into `UNLOCK_COSTS`). **Worn charms are drawn top left of the HUD** (`hud/CharmHud`; second row for Pure, washed pale; moved down to y=150 for map wearers, creative and spectator so Xaero's minimap isn't covered). **Player list**: chest-charm icon before each name (an item-atlas sprite in the name), charm total after it (`charm/TabCharms` sends `TabCharmsPayload`, `client/TabCharmsClient`, `PlayerTabOverlayMixin`). **Discord** also posts every notch, every fragment and every Pure charm by name, plus a line when notches or fragments are complete (the first-fragment and Pure of Heart advancements no longer post). **Remembrance** across Nether/Overworld points at the matching spot (x8 or /8, level trail) and says top left where you died; the End only gets the text. **Portal fixes**: an exit in a chunk not loaded since the server start is loaded on entry (it used to do nothing), particles show past 32 blocks, a wall exit with no room keeps you against the wall (not inside the block opposite), teleported mobs get a portal ticket. **Tiny fix**: size modifiers are saved, so a relog never loads a Tiny wearer full size. "Stuck in blocks while walking around as Tiny" was **not reproduced**; ask where it happens if reported again. 222 server tests passed. **The HUD icons, death text, tab list and the new notch row are unseen in a real client** (client gametest not run).
- Note: any block read of a portal keeps its chunk loaded, so a portal chunk stays loaded once visited.

## Older status (2026-12-21)
- Latest change (version 1.1.2): **Discord announcements** (`charm/DiscordAnnouncer`; server only): every mod advancement a player completes is posted to a Discord webhook as a coloured embed (rarity colour; gold for the fragment / all / Pure ones). Config file `config/randywinterclassic26.json` (written as a template on first start): `discord_webhook_url` (empty = off; must start `https://discord.com/api/webhooks/`) and `discord_min_rarity` (default RARE; charms below it are quiet; fragment, collect-everything and both Pure advancements always announce). Sent from a background thread, batched (up to 10 embeds a message, 2.3 s apart, honours 429), mentions off, names escaped, the URL is never logged, failures only log. Joining announces nothing (catch-up is silent: `CharmAdvancements.award(..., announce)`). The user chose none of the defaults (asked, not answered). **Never put the webhook URL in the repo or in this file.** New command `/charms removeall <players>` (`Charm.forgetAll`: collection, worn and Pure; notches, fragments and advancements stay). `DiscordTests` (the sink is injected with `DiscordAnnouncer.configureForTest`; not tested against a real Discord). Test caution: all fake players are named `test-player` and tests run in parallel, so never run a command with a player selector in a gametest.
- 58 charms, all implemented, with recipes, icons, advancements and tests. 213 server gametests passed on the last
  code change. The client gametest was updated for it but not run to completion (the user will test in-game).
- Latest change (2026-12-21, version 1.1.1): two advancements, **Pure of Heart** (make any charm Pure) and **Why not?** (make every qualifying charm Pure; `CharmAdvancements.PURE_ANY/PURE_ALL`, awarded in `Charm.purify` and on join); keys reassessed (see Keys); `LoadoutSweepTests` now also sweep every legal pair and 200 random loadouts with all qualifying charms Pure; `CharmsUiClientTest.pureScenes` (real mouse: recipe panel, shift + click, pure row, the sixth pure charm refused, Pure Ender Chest + Pure Super Satchel button) and the whole client suite passed. Before that: **Pure Charms** (user request; see How charms work and Recipes): 21 qualifying charms can be made Pure by **Shift + left click** in the menu (Dragon's Breath around a flower, charm owned); a Pure charm is the same charm for 0 notches, worn in **five extra pure-only slots** (a new row under the equipped row, so the menu is 8 px taller and the scroll window 12 px shorter), drawn pale white by a translucent wash in the menu. **Client drawing and the shift-click are unseen in game and not in the client gametest; the chest render and dropped/item icons are NOT pale (only the menu is).** Before that (2026-12-21): an inventory **Charms button** (Shrimp icon); the Shrimp Charm in the menu was never drawn (clipped by the scroll window; fixed); three flaky tests fixed (Silk/Fortune sample size, merged diamonds in One Shot, a timed delay in Notch tests). Before that (UI audit): `CharmsUiClientTest` (a second client gametest: hovers every charm's recipe, menu states and in-world scenes for the Hat, Toothbrush, Portal, Mimic, Prop, X-Ray, Invisibility, Ironclad, Wolfpack, Zoom, Night Eye, Tide; screenshots in `build/run/clientGameTest/screenshots/`, about 150 with the old test). Fixes it led to: the notch-cost header was unreadable; the next notch is now a full **slot in the notch row** showing the item it costs (green frame if owned, red if not, click it to unlock; the old icon at the right end is gone, and the divider and scroll window moved down 6 px); the recipe panel's "Needs X" text no longer takes the charm's rarity colour (it was unreadable), and Shrimp's fragment icons no longer overlap its "Every other charm" line; the Portal tooltip no longer says portals vanish on death or logout; a **zoom readout** ("Zoom 4.0x") under the crosshair. User changes the same day: Invisibility also hides the wearer's own third-person view; Icarus' no longer needs Double Jump; **Gentle mode** for the Shrimp Charm (key **N**; see Numbers); the **Necromancer Charm** (Epic; see the table), and **Ironclad, Wolfpack and Necromancer are now one family** (one worn at a time; `Charm.family()`). Before that: **all default keys re-laid out** (see Keys; the client gametest was updated but not run); the Charms menu now shows the item the next notch costs as an icon beside the "Notches" label (green or red count, clickable), every locked pip has a tooltip, and the tooltip lists the cost of all eight notches (**drawn by code that has not been seen on a real client**). Before that: eight more recipes got place-specific items (Dream Luck: deepslate emerald ore; Tide: sponges; Veinminer: ancient debris; The Rival: Pigstep disc; Enderman: Dragon Head; Super Health: Wither Skeleton Skull; Super Strength: Ominous Trial Key instead of the Heavy Core; Phoenix: 2 Totems + 2 Dried Ghasts) and One Shot now needs the Heavy Core. Before that: nine recipes now need items from particular places (user-approved list: Lucky, Wisdom, Ironclad, Keepsake, Icarus, Satiety, Explosive Arrow, Basic Satchel, Zoom; see Recipes). An assessment also flagged Super Strength (Heavy Core is ominous-vault only), Phoenix (4 Totems), Giant and One Shot as hard; the user has since changed Super Strength and Phoenix (see Recipes); Giant and One Shot stay hard on purpose. Before that: **Flashtime was removed from The Rival** (user); everything that breaks blocks now drops them (Viltrumite flight, punches, slam and crash craters; One Shot's tunnel, whose containers spill); The Rival's tooltip now reads "I HAVE... NO RIVAL!". Before that (2026-12-21): portals are now saved with the world (kept through relog and death, cleared when the charm comes off); the Shrimp Charm now needs all four fragments and every other charm (the recipe panel shows "Every other charm: n/56"); the Dream Luck icon and the Lucky / Dream Luck names. Before that (2026-12-20): a rebuilt Charms menu (see How charms work: Hollow Knight layout, collection sorted by rarity in a scrolling list with a section per rarity, no changes in combat; **drawn by code that has not been seen on a real client**, so run the client gametest and look at the menu screenshots) and charm names without "Charm" ("Icarus", "Basic Mining", "Shrimp"); before that the Hat and Toothbrush Charms (the menu grid is now seven rows, so the client gametest's click positions and the menu screenshots need a look; hat drawing unseen in game); before them the Ironclad and Wolfpack Charms (summoned helpers, `DefenderPower`); before them the Portal Charm (Epic, two keys, any dimension; particles only, no see-through view yet; unseen in game); before it Mimic and Prop Charms, then mob morphs, grid snapping and the 60 s / 45 s timers (client drawing unseen in game); Enderman + Super Map teleport to Xaero waypoints (Super Map now costs 3 notches);
  added the Invisibility and X-Ray Charms; their client side (hiding, outlines) is not
  yet seen in game. Also the middle (Rare) tier of the seven families was removed; each is now Basic X →
  Super X. Before that (2026-12-19): a grabbed player is no longer kicked for floating; One Shot spares XP orbs; the five
  Legendaries are confirmed as the full set. **The user was told to replace the old jar on the server and every
  client**; it isn't known whether they have.
- The user has built the jar and launched it. A friend of theirs hit "Incompatible mods" from an older Fabric
  Loader (see Deploying). **A full two-player trial on a dedicated server has not been reported.**
- Mod metadata is final (user, 2026-12-21): name "Randy Winter Classic Invitational 2026 Mod", description "Required to join the server.", authors Roview and Claude, the Shrimp Charm as the icon, CC0 licence, no contact links.
- Git: work is on `main`. `origin` is a GitHub repository; `.github/workflows/build.yml` runs `./gradlew build`
  on every push and pull request and uploads `build/libs/`. Push only when the user asks.
  As of 2026-12-19 local `main` is many commits ahead of `origin/main`: nothing from this work has been pushed.
- `README.md` is still the Fabric template text. `LICENSE` is CC0.

## Versions
- Minecraft 26.4.1 · Java 25 · Fabric Loader 0.20.1 · Fabric API 0.170.0+26.4.1 (see `gradle.properties`).
- Loom 1.20-SNAPSHOT (plugin id `net.fabricmc.fabric-loom`) · Gradle 9.9.4 (wrapper).
- Xaero's Minimap `fabric-26.4-26.6.4` and World Map `fabric-26.4-1.47.5`, from Modrinth's maven, `runtimeOnly`.
- Mod id `randywinterclassic26`; package `org.roview.randywinterclassic26`; mod version 1.3.6 (1.3.6: the fall's charm faces the viewer, Pure Shrimp tooltip, a client test for the newest features; 1.3.5: the fall's beam is full height at once, user; 1.3.4: preview as bystander or Viltrumite; 1.3.3: the preview lifts you; 1.3.2: the fall's rays and beam drawn as real light; 1.3.1: the big Viltrumite fall, plainer Pure Shrimp, recoil, Phoenix 90 s, Shroud rule; 1.3.0: one Viltrumite, /charms add and remove; 1.2.0: any-order notches, HUD and tab list charms, portal/Tiny/Remembrance fixes; 1.1.2 added Discord announcements and /charms removeall; 1.1.1 added the two Pure advancements, pure sweeps and a full test pass; 1.1.0 added Pure Charms, armor-off and the flight music; 1.0.2 was before them; 1.0.1 fixed the Necromancer icon; 1.0.0 was released first, with a corrupt Necromancer icon; releases are GitHub Releases tagged `v<version>` with the jar attached, and the `version` in `gradle.properties` must be bumped for each).
  `RandyWinterClassic26.id("x")` makes `randywinterclassic26:x`.
- Loom uses `splitEnvironmentSourceSets()`. `gradle.properties` turns on parallel builds and the configuration
  cache, with `-Xmx1G`.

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

## Working with this user
- **Ask (AskUserQuestion) about game design:** balance, recipes, notch rarity, how a feature should feel. Don't ask
  about implementation details; pick a sensible default and say so.
- When they ask how something would work ("explain before you code"), explain and wait.
- Requests often arrive as a list of several features in one message, and new ones may arrive mid-task. Do all of
  them.
- They often ask "list every charm": answer from the table below.
- **They rarely playtest and won't find edge cases. The gametests are the safety net.** Every new charm or power
  gets tests, including a control case (the same scenario with no charm) and edge cases (death, /kill,
  keepInventory, blocks in the way, respawn, relog). Test UI by clicking it with the real mouse in the client test:
  two inventory buttons were dead for a long time because the test only used a key.
- When they report "X doesn't work", reproduce it in a test before fixing it.
- Their answers can be very short ("Yes, yes, and 5") and refer to numbered or listed questions. If a short answer
  can be read two ways, say which reading you took: "5" once meant five Legendaries in total, not five more.
- Report plainly and briefly, and say what was not tested.
- Keep their personal details (name, email) out of anything sent to outside services, and out of this file.

## Workflow
- Run only simple, fast tests while implementing; the user tests extensively later (user, 2026-12-20). Don't run the
  client gametest or repeated test runs unless asked.
- After every change run `./gradlew build` and fix all errors before saying you're done. The build also runs
  every server gametest (see Testing), so a passing build means the tests pass. It takes about 30 s.
- Don't run `./gradlew runClient`: the user tests in-game themselves. `./gradlew runClientGameTest` is allowed
  (the user approved it on 2026-12-18). It opens a real game window, plays a scripted session and saves
  screenshots, in about 2.5 minutes. Run it only when the user asks.
- The client test and the build share `build/`: run them one after the other, never at the same time.
- Commit after each working feature, on `main`. End every commit message with a `Co-Authored-By:` line naming
  the Claude model that wrote it, e.g. `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- Commit messages are descriptive: the subject says what changed for players, and the body explains the design
  and lists the tests. See `git log` for the style.
- Keep this file up to date in the same commit as the change it describes.

### Looking up vanilla and Fabric API code
- Vanilla sources (decompiled by Loom) are jars in the project:
  `.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-common-<hash>/26.4.1/minecraft-common-<hash>-26.4.1-sources.jar`
  and the `minecraft-clientOnly-<hash>` equivalent. Unzip them into a scratch folder (e.g.
  `unzip -qo <jar> -d <scratch>/mc/common`) and grep. If missing, run `./gradlew genSources`.
- Fabric API ships no sources jars in the Gradle cache. Its class jars are in
  `~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/<module>/...`. Unzip one and use
  `javap -p -cp <dir> <class>` to read signatures.
- Xaero jars are under `~/.gradle/caches/modules-2/files-2.1/maven.modrinth/`.

## Terminology
- Item names omit the word: "Icarus", "Basic Mining", "Shrimp" (user, 2026-12-20; the tooltip line "Epic Charm" and prose in this file still say Charm). Keep new names to the bare name.
- They are **Charms**. Never say "Totem" or "Emblem" for mod items (old names).
  Vanilla's **Totem of Undying** keeps its name, and so do vanilla method names like
  `checkTotemDeathProtection`.
- Families that are not Basic/Super: Ironclad, Wolfpack and Necromancer (one of them worn at a time; special case in `family()`). Charm families are named **Basic X** (Uncommon) → **Super X** (Epic), with no middle tier (user, 2026-12-20).
  New families must follow this pattern. `Charm.family()` derives the family from the item id by stripping `basic_`/`super_`, so the ids
  must follow it too (`basic_strength_charm`, `super_strength_charm`). Four special cases are
  written into `family()`: the two jump charms are one family, Hearth and Satiety are one family (Satiety requires
  Hearth), and Tiny and Giant are one family.
- The Luck pair is shown as **Lucky** (Uncommon) and **Dream Luck** (Epic) (user, 2026-12-21); their ids stay `basic_luck_charm`/`super_luck_charm`, which `Charm.family()` needs.
- Old internal ids that players never see: `wings_charm` = Double Jump; `heartbeam*` = One Shot.

## How charms work (user decisions; don't change without asking)
- **Charms are never items in survival.** Crafting a charm adds it to the player's permanent **collection**.
  Charms can't be dropped, traded or lost, and are kept through death and respawn.
- **Crafting happens in the Charms menu.** Click an uncrafted charm; if the inventory holds the ingredients
  (anywhere, any stacks) and the player owns any required charm, it's crafted. There is no crafting table recipe
  and no workstation (a Charm Workstation block existed briefly; the user had it removed).
- **Each charm can be crafted only once.**
- **Upgrades** (Super X needs Basic X) need the lower tier *in the collection*. It isn't used up:
  the player keeps both. Recipes don't put charms in the grid; required charms are a separate `requires` list.
- **Pure charms (user, 2026-12-21):** 21 charms qualify (`ModItems.PURE_FLOWERS`: Quiver, Magnet, Night Eye, Feather, Gill, Hearth, Lantern, Wisdom, Angler, Sprinter, Zoom, Remembrance, Hat, Basic Map, Ender Chest, Basic Satchel, Shroud, Keepsake, Satiety, Super Satchel, Super Map). A Pure charm is not a separate item or a separate entry: once a qualifying charm is **owned**, the recipe panel shows its **Pure recipe** (8 Dragon's Breath around one flower, a different flower each) and **Shift + left click** crafts it (button `CharmMenu.PURIFY_BUTTON + i`, server `CharmRecipe.pureFor(...).craft`; the charm stays in the collection, nothing else is used up, once only). It is the same charm in every way except it **costs 0 notches**, is worn only in one of **`Charm.PURE_SLOTS` = 5 extra slots** (separate from the nine; up to 14 worn), and shows pale white in the menu. The one-per-family rule still applies across both kinds. Purifying a worn charm keeps it worn in a pure slot, or takes it off if the five are full. `Charm.equipped(player)` still lists everything worn (so every power works unchanged); `equippedNormal` / `equippedPure` split it, and `Charm.cost(player, item)` is 0 for Pure. State: attachment `pure_charms`. `Charm.forget` clears it.
- **Equipping:** in the Charms menu, click an owned charm to equip it or take it off. **Not for 10 s after you deal or take damage** (`CombatLock`; only the menu checks it; creative players are exempt; the menu shows a countdown). No overcharming: a charm that doesn't fit can't be equipped (user's choice). The menu opens with **K**
  only, **and by a Charms button on the inventory screen (the Shrimp Charm icon, right of the Ender Chest button; the user asked for it back on 2026-12-21)**. There is still no charm slot in the inventory.
- **Notches:** at most 9 charms equipped (`Charm.SLOTS`), sharing a budget of up to 9 notches (`Charm.NOTCHES`).
  - Cost by rarity (`CharmRarity`; `CharmItem.withNotches` overrides it, used for Super Map): Common 1, Uncommon 2, Rare 3, Epic 4, Legendary 6, Mythic 9. The Shrimp
    Charm fills all nine.
  - Players start with 1 notch. Each locked pip in the menu shows an item; clicking it spends that item on a notch,
    each item once, **in any order** (user, 2026-12-24): diamond, nautilus shell, sniffer egg, breeze rod, Totem of Undying, goat horn, echo shard, Enchanted Golden
    Apple (`Charm.UNLOCK_COSTS`). Unlocking is free in creative.
  - Only **one charm per family** can be equipped at a time.
- **Shroud can't be worn with any Legendary or Mythic charm** (user, 2026-12-24; either order, Pure ones included, so also the Pure Shrimp; `EquipResult.TOO_FAMOUS`; old loadouts lose the Shroud).
- **Powers apply only while equipped**, never from holding the item.
- **The chest render** (`CharmLayer`) shows the rarest equipped charm on the player's chest; everyone sees it. It
  sits on the chestplate if one is worn, otherwise on the shirt (it must not float).
- **Charm items** still exist, for icons, names and tooltips, and in the COMBAT creative tab. If one appears as an
  item (creative, `/give`), right-clicking it adds it to the collection and uses it up. Dropped charm items and
  Shrimp Fragment items (`RarityItem`) never despawn, can't be destroyed, are rescued from the void, render
  larger, hover, glow, and give off rarity-coloured particles.
- **Recipe costs follow rarity, and a few recipes send players to a place** (sniffer egg notch, amethyst, bells, elytra, scutes, glow berries, wind charges):
  - Basic tier: early-game items.
  - Super tier: boss or treasure items (Nether Star, Heart of the Sea, Heavy Core, Totem of Undying).
- **Flight:** survival flight is **revoked** each tick for any survival player who isn't wearing the Shrimp Charm
  (`ViltrumitePower`) or a working Icarus' Charm (`IcarusPower.canFly`). Any future flight power must be added to
  `ViltrumitePower.mayFly`, or it will be cancelled.
- **Fairness rules already in place** (keep them for new powers):
  - Area powers skip creative players and anyone the user may not hurt, e.g. teammates without friendly fire
    (`ViltrumitePower.spared`).
  - Block-breaking powers respect their gamerule and adventure mode (`mayBuild`).
  - Block drops are never multiplied for blocks that drop themselves (no place-and-rebreak duplication).

## The Viltrumite (user, 2026-12-24; `charm/ShrimpThrone`, `charm/ShrimpFall`)
Two server-wide stages, saved with the world (`shrimp_throne`).
- **First stage:** only one player at a time may wear the Shrimp Charm (others can craft it but get `THRONE_TAKEN`; the first to put it on after it frees up wins). It **can't be taken off** (menu only refuses; admin commands work); the menu asks for a second click before putting it on. Pure slots still work. Held while offline. Others in the same dimension within 1000 blocks get a pink boss bar: name, health, arrow and distance (Shroud doesn't hide it).
- **When the Viltrumite would die** they don't, and **a Totem of Undying does not work** (not used up either): they lose the Shrimp Charm and all four fragments, keep everything else, are healed, and can't be hurt for the whole show plus 30 s (`/kill` and the void still work; they can still attack).
- **The show** (`ShrimpFall`, 35 s; user: massive and dramatic): a gong (`sounds/viltrumite_gong.ogg`, synthesised by us) heard by everyone; after 2 s players and mobs within 48 blocks levitate (no fall damage for them) while the fallen drifts down with Slow Falling; a Shrimp Charm grows to 22 blocks, spins and rises; Ender Dragon death rays and a beacon beam (drawn by each client, `client/render/FallShowRenderer`, told by `FallShowPayload`; the server owns the charm, fragments, sparks and sounds); it cracks into the four fragments, which hang turning white then grey with the subtitle "The Shrimp Has Been Made Pure"; they scatter; everyone falls. Items are display entities, nothing collectable; they billboard (CENTER) so they never show edge-on, and are moved by entity position, not by transformation offset. The first version's rays and beam were stretched glass blocks and looked rough (user). `/charms viltrumite preview [bystander|viltrumite]` plays it where you stand and changes nothing (bystander, the default, floats with everyone; viltrumite is raised up to 25 blocks and drifts down); `reset` stops any running show.
- **Pure stage** (from then on): everyone else's Shrimp Charm and fragments are Pure; fragments earned later are too. Pure Shrimp = **0 notches** in a pure slot, removable, any number of wearers, no boss bar, kept through death, not shown on the chest or in the player list, and **crafted from the four fragments alone** (no "every other charm").
- **What a Pure Shrimp lacks** (user: normal health, no music, "neither" resistance nor healing): no extra hearts, armor or toughness, no 90% damage cut, no healing, not fireproof, own armor stays on, no flight music. It keeps flight, strength, speed, the moves, no fall damage, hunger or air use. In code, `ViltrumiteFlight.isViltrumite` = can fly; `isMighty` = the not-Pure one. One Shot kills a Pure Viltrumite.
- **Keys** (a 0-notch Shrimp can be worn with V/C charms): in Viltrumite flight V and C are the Shrimp's, otherwise the other charm's (`CharmKeys.shared/shrimp`). Icarus' ceiling doesn't apply during Viltrumite flight.
- `/charms viltrumite reset` starts the first stage again (everyone keeps the charm, ordinary and unworn); `/charms viltrumite release` frees it from the current holder, offline or not.
- **Tests run with the rules off** (`ShrimpThrone.setEnforced(false)` in `XaeroTestSetup`); `ThroneTests` turns them on in `alone_` batches. Never run a command that names a player outside an `alone_` test.

## The charms (58; `ModItems.CHARMS` is sorted by rarity, Common first, Shrimp last)
| Charm | Rarity | What it does | Code |
|---|---|---|---|
| Growth | Common | Empty-hand right-click = infinite bone meal (not in adventure mode) | GrowthPower |
| Quiver | Common | 25% chance a shot uses no arrow (that arrow can't be picked up) | CommonPowers, ProjectileWeaponItemMixin |
| Magnet | Common | Pulls items within 6 blocks | CommonPowers |
| Night Eye | Common | Night vision (doesn't touch real potion effects) | CommonPowers |
| Feather | Common | −50% fall damage (attribute) | ModItems |
| Gill | Common | More oxygen, faster underwater mining (attributes) | ModItems |
| Hearth | Common | Less hunger (exhaustion ×0.7) | PlayerCommonCharmsMixin |
| Lantern | Common | Moving light block around you (never replaces blocks; cleans up) | CommonPowers |
| Wisdom | Common | +25% XP | PlayerCommonCharmsMixin |
| Angler | Common | +2 Lure, +1 Luck | FishingRodItemMixin, ModItems |
| Sprinter | Common | Sprinting costs half the hunger | PlayerCommonCharmsMixin |
| Zoom | Common | Hold **X** to zoom 4x, scroll for 2x–6x | ZoomClient, CameraMixin, MouseHandlerMixin (client) |
| Remembrance | Common | A particle trail, seen only by you, to where you last died (same dimension) | DeathGuidePower, EndermanAndGuide (client) |
| Hat | Common | A black top hat with a red band on your head, drawn for everyone (not while disguised or invisible; sits higher over a helmet) | HatLayer, AvatarRendererMixin (client) |
| Toothbrush | Common | Hold **J** for 3 s to brush your teeth: removes every potion effect (good ones too; Map and Tide charm effects return next tick); 30 s cooldown after finishing; letting go or taking it off stops it with no cooldown | BrushPower, BrushClient, Cooldowns |
| Basic / Super Mining | Unc / Epic | 2.5x mining; Super: insta-mine + Silk Touch (**with a Luck Charm too, Fortune applies wherever it changes the drop, e.g. ores, and Silk Touch everywhere else**, `MiningPower.dropTool`) | MiningPower, PlayerMiningMixin, ServerPlayerGameModeMixin |
| Lucky / Dream Luck | Unc / Epic | Fortune & Looting V / XX + Luck stat | LuckPower, ServerPlayerGameModeMixin, EnchantmentHelperMixin |
| Basic / Super Strength | Unc / Epic | Damage, knockback, knockback resistance, sweeping (attributes) | ModItems |
| Basic / Super Resistance | Unc / Epic | −15/40% damage after armor; Super: +4 hearts, fireproof | ResistancePower, LivingEntityMixin, EntityMixin |
| Basic / Super Health | Unc / Epic | +4/12 hearts; Super regenerates, even when starving | HealthPower |
| Basic / Super Map | Unc / Epic (Super costs 3 notches, not 4, so it fits with Enderman) | Xaero's minimap; Super adds the world map, waypoints, cave maps and radar (mobs and players) | MapPower, EffectsInInventoryMixin (client) |
| Shroud | Rare | Hidden from other players' radar and locator bar | ModItems (attribute), XaeroRadarMixin (client) |
| Invisibility | Epic | Fully unseen (armor, held items, name, and the wearer's own third-person view too, user 2026-12-21; the first-person hand stays; off radar and locator bar; mobs ignore you beyond 2 blocks); attacking or taking damage shows you for 3 s | InvisibilityPower, EntityRenderDispatcherMixin (client), LivingEntityMixin |
| X-Ray | Epic | Outlines players and all mobs within 32 blocks through walls, invisible ones too, not Shroud wearers; shows morphed players as themselves, tagged "(morphed as X)" | XrayPower, MinecraftGlowMixin (client) |
| Mimic | Rare | Key **H**: look like the player (skin, name) or mob you aim at; no Shroud wearers; mob form is a real no-AI mob that passes blows to you, and you shrink to its height (0.25 to 1.0). Can't deal damage while morphed; being hurt breaks it. **Morphs (Mimic and Prop) last 60 s, then 45 s cooldown however it ended** | MorphPower, MorphClient, AbstractClientPlayerMixin, AvatarRendererMixin (client) |
| Prop | Epic | Same key: look like the block you aim at (Prop Hunt): hidden like Invisibility, a block display follows you, 0.55 size, mobs ignore you; standing still 10 ticks snaps the block (and you) to the block grid; same rules and timers | MorphPower, InvisibilityPower |
| Necromancer | Epic | Undead mobs (`#undead`) never target you (`Mob.setTarget` mixin) and those within 16 blocks turn on whoever you hit or who hits you, unless that is another Necromancer wearer (then they stay neutral) or undead. Same family as Ironclad and Wolfpack | NecromancerPower, MobTargetMixin |
| Portal | Epic | Keys **V** (blue) and **C** (orange) put a portal on the block you aim at (up to 96 blocks; full, breakable blocks only; wall portal 1x2, floor/ceiling 1x1). Anything that walks, falls or flies into one leaves the other, in **any dimension**, with its speed turned to match (at least 0.3 out). Everyone can use them. One of each colour per player; a new one replaces the old. **Saved with the world** (user, 2026-12-21): they stay through relogs, deaths and restarts and work while the owner is offline; **taking the charm off clears them** (checked for online, living owners), as does a new portal of that colour or a broken wall. Drawn as dust particles | PortalPower, PortalData, PortalClient, PortalPayload |
| Keepsake | Rare | Dying keeps inventory and experience, as with keepInventory; no limit | KeepsakeMixin, KeepsakeRespawnMixin |
| Reach | Epic | Triple block and attack reach | ModItems |
| Tiny | Rare | 1/8 size, +30% speed, −5 hearts, half damage | SizePower, ModItems |
| Giant | Rare | The Giant mob's size (×6.67); speed and reach scale with it; separately +10 hearts, +6 damage, step, jump, safe fall. Never grows into blocks | SizePower, ModItems |
| Satiety | Rare | Never hungry; the hunger bar is hidden; requires Hearth, and only one of the two is worn | SatietyPower, CharmHud (client) |
| Tide | Epic | Breathe and move freely in water; Strength II, Resistance II and fast swimming while in it | TidePower |
| Infinity | Epic | Endless XP (level held at 9999, shown as ∞); your own XP is set aside and returned on removal or death | InfinityPower, InfinityMixin, CharmHud |
| Veinminer | Rare | Sneak-mine an ore or log to take the vein or tree (max 64, diagonals count; spares the tool's last durability point) | VeinminerPower |
| Ender Chest | Uncommon | Button on the inventory, right of the recipe book button, opens your ender chest | EnderChestPower, InventoryExtras (client) |
| Basic / Super Satchel | Unc / Epic | 18 / 54 extra slots in a panel right of the inventory; take pickup overflow and shift-clicks; spill when taken off or on death | SatchelPower, SatchelSlot, InventoryMenuMixin, SatchelPanel and Satchel* mixins (client) |
| Double Jump | Uncommon | One extra jump in mid-air that restarts the fall; the next press opens an elytra | DoubleJumpPower, LocalPlayerMixin (client) |
| Double Double Jump | Rare | Three extra jumps; requires Double Jump, and only one of the two is worn | DoubleJumpPower |
| Snowstorm | Uncommon | Snowballs damage, slow, freeze | ProjectilePowers, SnowballMixin, ThrowableBallProjectileMixin |
| Homing | Epic | Arrows/tridents curve to targets they can see | ProjectilePowers, AbstractArrowMixin |
| Explosive Arrow | Epic | Full-draw bow / crossbow shots explode (no block damage by default) on any hit, **and in flight when they pass within 2.5 blocks of an enemy**, so near misses hurt too (area damage) | ProjectilePowers, AbstractArrowMixin |
| Ironclad | Uncommon | An iron golem (player-created, so it spares you) appears and goes for your attacker when you take damage; 5 min cooldown; one at a time; gone when you die, log out or take the charm off; no drops | DefenderPower, Cooldowns |
| Wolfpack | Rare | A tamed wolf per heart lost (rounded up), at most 30 alive, each a random breed and voice, for 30 seconds each; no cooldown; gone when you die, log out or take the charm off; no drops | DefenderPower |
| Phoenix | Legendary | Cheats death (before a held Totem of Undying): full health, 8 s Strength and Speed, 8-block burst (6 hearts, fire, knockback); 90 s recharge (user, 2026-12-24) | PhoenixPower, Cooldowns, LivingEntityMixin, ClientPacketListenerMixin |
| One Shot | Legendary | Key **V**: a one-second charge, then a half-second 64-block chest beam with recoil that kills in one hit (Phoenix and Totem of Undying still save; a Viltrumite loses 70 hearts) and erases a 3x3 tunnel of everything breakable, with drops (containers spill). Items and XP orbs already on the ground are spared. 60 s cooldown | HeartbeamPower, Cooldowns, HeartbeamClient, BeamPayload, FireBeamPayload |
| The Rival | Legendary | Speedster: hold Sprint through 3 gears to 70 b/s, up walls and over water/lava; hold **V** to phase through walls; quick healing, no fall damage or hunger, normal health | RivalPower, RivalClient, ServerLevelMixin, ClientLevelMixin, PlayerPhaseMixin |
| Icarus' | Legendary | Creative-style flight with no time limit; wings fail above y=200 (just over the clouds), then real fall damage; they mend after 30 s on the ground. Its recipe no longer requires Double Jump (user, 2026-12-21) | IcarusPower, PlayerFallMixin, IcarusWingsLayer |
| Enderman | Legendary | Key **V**: teleport to the block you look at, up to 128; 0.5 s cooldown; never through a ceiling. **With the Super Map Charm worn too**, Xaero's Teleport on a waypoint works without operator rights: same dimension, 10 s cooldown | EndermanPower, WaypointTeleportPower, Cooldowns, EndermanAndGuide, WaypointTeleportClient and XaeroWaypointTeleportMixin (client) |
| Shrimp | Mythic | Viltrumite at full power (see Numbers) | ViltrumitePower, ViltrumiteFlight, ViltrumiteCombat, ViltrumiteMoves, ClientViltrumiteFlight, ViltrumiteClient, SupermanPose |

The table is grouped by theme, but the menu lists charms by rarity (`ModItems.CHARMS` sorts stably, so charms of one rarity keep the order they are written in), nine per row; the Shrimp Charm is drawn apart.

## Numbers
Tuning numbers are `static final` constants at the top of each power class, or `Stats` entries in `ModItems`.
Keep them easy to find and change. Speeds in code are blocks per tick (×20 = blocks per second).

**Attribute charms** (health in hearts)
- Strength Basic / Super: damage +2/7, knockback +0.5/2, knockback resistance 0/0.5, sweeping +0.5 (Super).
- Health: +4/12 hearts; Super regenerates every 30 ticks.
- Luck stat: +1/6.
- Gill: oxygen bonus +2, submerged mining +0.8. Tide also sets full water movement efficiency.
- The Rival: movement +100%, attack speed +100%, block breaking +100%, step +0.5, movement efficiency, no fall damage.

**Shrimp Charm** (`ModItems.viltrumiteAttributes`, `ViltrumitePower`, `ViltrumiteFlight`, `ViltrumiteMoves`)
- Attributes: punches 40 damage, 100 hearts, armor +10, toughness +8, knockback resistance 1, knockback +5, no fall
  damage, movement +100%, mining +600%, step +0.5, jump +0.3, oxygen +30.
- **Armor is switched off while worn** (user, 2026-12-21; `ViltrumitePower.armorOff`): the armor stays on but gives no armor/toughness/attribute bonuses (`LivingEntityArmorMixin` skips them for new armor, `ViltrumitePower.syncArmor` removes and restores the rest on the charm going on/off), its enchantments do nothing (`EnchantmentHelperArmorMixin`), it takes no wear, and it isn't drawn (`AvatarRendererMixin` empties the render state's head/legs/feet/chest items; an elytra stays; the chest charm then sits on the shirt and the Hat sits low). Not covered: armor effects outside attributes and enchantments (turtle helmet, piglins and gold armor, carved pumpkin, mob heads, trims). Drawing unseen in game.
- **Flight music** (user, 2026-12-21; their `flying_sound.mp3`, converted to a mono `sounds/viltrumite_flight.ogg`, streamed, carries 48 blocks via `attenuation_distance` in `sounds.json`): a looping sound follows every flying Viltrumite, quieter with distance, full volume for the flyer (`FlightSoundClient`, `ModSounds`). Clients decide who is flying from what they see (`SupermanPose.limbsStill`: own flight state, others' airtime of 15 ticks), so a Viltrumite who has simply been in the air 15 ticks also plays it. Defaults chosen without the user's answer: hover counts, loops, flyer hears it. It keeps playing 3 seconds after the flight ends (`GRACE_TICKS`, user request) so a quick take-off again doesn't restart it; death or leaving the world stops it at once. **Unheard in a real client.** The source mp3 sits untracked in the project root; it isn't committed.
- Ignores 90% of damage after armor, except Legendary charm damage and hits from another Viltrumite. Heals a heart
  every 10 ticks. No hunger or air use. Fireproof.
- Flight (double-tap jump): hover (0.55), WASD drifts, Space/Shift up and down. Hold Sprint to fly where you look:
  cruise, supersonic after 30 ticks, hypersonic after 70 (max 5.0 = 100 b/s). It tunnels through **anything
  breakable**, as One Shot does (not fluids; chest contents spill). Ramming and hard impacts hurt nearby creatures.
- **Gentle mode** (key **N**, toggle, kept through death and relog; `ViltrumiteCombat.GENTLE`): no ramming, impact craters, slam, terrain smashing or crash damage; flight stays fast; **C** carries without the 8 s limit or cooldown, a second C puts the victim down softly (Slow Falling), and being dragged into terrain hurts nobody. Punches and hand mining are unchanged. The HUD shows "Gentle mode ON/off [N]".
- **V** slam (in the air): 40 damage, 10-block radius, crater, 5 s cooldown.
- **Everything a Viltrumite or One Shot breaks drops its items** (user, 2026-12-21; `ViltrumiteFlight.breakDropping`). Craters are broken by hand, not by the explosion, whose drops mostly decay. Break effects are sampled (one block in 8 to 12), so big tunnels don't bury clients, but the item entities are real: tunnelling through a mountain makes many.
- **C** grab, then throw: reach 5, held at most 8 s, throw speed 3.5, 3 s cooldown.
- Charged punch (hold attack with an empty hand, not aiming at a block, release after 20 ticks): 60 damage,
  launch 4.0, reach 6, 30-tick cooldown.

**The Rival** (`RivalClient`, `RivalPower`)
- Gears 0.9 / 1.9 / 3.5 (18 / 38 / 70 b/s), second after 15 ticks, third after 40. Climbs at 1.0.
- Phasing: up to 3 s, refills 1 tick per 3 ticks. Ending inside a wall returns you to where you were last clear.
- Heals half a heart every 10 ticks.

**Others**
- One Shot: recoil 1.1 b/t back from the aim on firing (small hop); 20 ticks charging (orb, closing ring, rising whine; user, 2026-12-24), 10 firing, range 64, 3x3 tunnel, 60 s cooldown; 140 damage to a Viltrumite. With
  griefing off the beam pierces 2 solid blocks and stops at the next.
- Phoenix: 90 s recharge, burst radius 8, 12 damage, 100 ticks of fire, 8 s of fury.
- Icarus: ceiling y=200, warning 16 blocks below it, 30 s to mend.
- Enderman: range 128, 10-tick cooldown.
- Homing: range 24, 50° cone, turn rate 0.2, for 60 ticks. Explosive Arrow: power 2.5.
- Snowstorm: 3 damage, 40 ticks slow, 80 ticks freeze.
- Magnet: range 6. Lantern: light level 14.

## Recipes
Source of truth: `client/datagen/ModRecipeProvider.java`. "+ X" means the charm X must be owned.
| Charm | Ingredients (summary) |
|---|---|
| Growth | bone block, saplings, moss blocks |
| Quiver | bow, 2 arrows, 2 string |
| Magnet | compass, iron ingots, redstone |
| Night Eye | golden carrot, glow ink sacs, glowstone dust |
| Feather | leather, feathers |
| Gill | pufferfish, kelp, prismarine shards |
| Hearth | campfire, bread, hay bales |
| Lantern | lantern, torches, glowstone dust |
| Wisdom | book, lapis, amethyst shards |
| Angler | fishing rod, cod, string |
| Sprinter | leather boots, sugar |
| Zoom | glass, iron ingots, spyglass |
| Remembrance | compass, bones, iron ingots |
| Hat | black wool, red wool, leather |
| Toothbrush | bone meal, string, sticks |
| Basic Mining | iron pickaxe, iron blocks, coal blocks |
| Super Mining | Nether Star, netherite ingots + Basic |
| Lucky | gold block, 2 rabbit feet, emeralds |
| Dream Luck | Heart of the Sea, deepslate emerald ore (needs Silk Touch), gold blocks + Lucky |
| Basic Strength | iron sword, iron blocks, blaze powder |
| Super Strength | Ominous Trial Key, netherite ingots + Basic |
| Basic Resistance | iron chestplate, iron blocks, obsidian |
| Super Resistance | Totem of Undying, shulker shells + Basic |
| Basic Health | golden apple, gold ingots, glistering melon |
| Super Health | Enchanted Golden Apple, Wither Skeleton Skull (centre), 4 gold blocks + Basic |
| Basic Map | compass, map, paper, copper ingots |
| Super Map | recovery compass, echo shards, gold blocks + Basic |
| Shroud | black wool, phantom membranes, glow ink sacs |
| Invisibility | Creaking Heart, phantom membranes, fermented spider eyes |
| X-Ray | spyglass, echo shards, spectral arrows |
| Mimic | ender pearls, fermented spider eyes, eye of ender |
| Prop | shulker shells, obsidian, echo shard |
| Necromancer | Ominous Trial Key, phantom membranes, Wither Rose, bone blocks |
| Portal | crying obsidian, ender pearls, eyes of ender, echo shard |
| Keepsake | ender chest, gold ingots, armadillo scutes |
| Reach | Heart of the Sea, eyes of ender, sticky pistons |
| Tiny | brown mushroom blocks, rabbit hide |
| Giant | red mushroom blocks, slime blocks |
| Satiety | netherite hoe, golden carrots, glow berries + Hearth |
| Tide | Heart of the Sea, nautilus shells, sponges |
| Infinity | Nether Star, lapis blocks, bottles o' enchanting |
| Veinminer | diamond pickaxe, iron axes, diamonds, ancient debris, redstone blocks |
| Ender Chest | ender chest, ender pearls, obsidian |
| Basic Satchel | chest, leather, turtle scutes |
| Super Satchel | ender chest, diamond blocks, shulker shells + Basic |
| Double Jump | feathers, slime balls, iron ingot |
| Double Double Jump | breeze rods, slime balls, feathers + Double Jump |
| Snowstorm | powder snow bucket, snow blocks, packed ice |
| Homing | lodestone, spectral arrows, eyes of ender |
| Explosive Arrow | End Crystal, TNT, wind charges |
| Ironclad | iron ingots, carved pumpkin, village bell |
| Wolfpack | bones, raw beef, wolf armor |
| Phoenix | Enchanted Golden Apple, 2 Totems of Undying, 2 Dried Ghasts, blaze rods |
| One Shot | Heavy Core (centre), End Crystals, 4 redstone blocks |
| The Rival | Nether Star, 3 echo shards, a lightning rod (top-left corner), rabbit feet, sugar, Music Disc Pigstep |
| Icarus' | Nether Star, elytra, feathers, honeycomb, phantom membranes, 2 resin clumps |
| Enderman | Nether Star, dragon's breath, ender pearls, Dragon Head, 2 chorus fruit |
| Pure version of each qualifying charm | 8 Dragon's Breath around a flower (own the charm; shift + click): Quiver red tulip, Magnet cornflower, Night Eye closed eyeblossom, Feather white tulip, Gill blue orchid, Hearth orange tulip, Lantern torchflower, Wisdom allium, Angler azure bluet, Sprinter dandelion, Zoom oxeye daisy, Remembrance lily of the valley, Hat pink tulip, Basic Map poppy, Ender Chest open eyeblossom, Basic Satchel sunflower, Shroud wither rose, Keepsake peony, Satiety rose bush, Super Satchel lilac, Super Map pitcher plant (`ModItems.PURE_FLOWERS`; recipe files `charm/pure_<id>.json`, flag `pure`) |
| Shrimp | (Pure stage: the four fragments only) **no items**: all four Shrimp Fragments + **every other charm in the collection** (user, 2026-12-21; the recipe flag `every_other_charm`, so new charms count automatically; the Legendaries are no longer named in it) |

## Keys, commands, gamerules
**Keys** (user asked for a re-layout, 2026-12-21; all rebindable, in the "Charms" controls category, `CharmKeys`).
Seven default keys, six of them for the left hand (the right hand holds the mouse), none on punctuation:
| Key | Does |
|---|---|
| **V** | the primary power: One Shot (fire), Enderman (teleport), The Rival (hold to phase), Shrimp (slam, in the air), Portal (blue) |
| **C** | the secondary power: Shrimp (grab, then throw), Portal (orange) |
| **X** | hold to zoom (Zoom) |
| **H** | morph / unmorph (Mimic, Prop) |
| **J** | hold to brush your teeth (Toothbrush) |
| **N** | toggle Gentle mode (Shrimp) |
| **K** | the Charms menu |
The punch, flight and double jump use vanilla's attack, sprint and jump keys.
- **Pure charms and keys (reassessed 2026-12-21):** Pure charms cost 0 notches, so more can be worn together, but none of the charms that share a default key (V, C, H) can be Pure, and the only Pure-able charm with a key is Zoom (X, which nothing else uses). So no new conflicts; `PureCharmTests.noKeySharingCharmCanBePureSoNoKeyConflictsAppear` fails if that ever changes. Mimic and Prop can be worn together (7 notches) and share H on purpose: one key, which acts on what you aim at. If you make a key-sharing charm Pure-able, give it its own key first.
- **Several abilities share a default key on purpose.** The Legendaries cost 6 notches (Shrimp 9) and Portal 4, so no
  two of the V group, and neither of the C group, can be worn together (checked by
  `MenuTests.charmsSharingADefaultKeyCannotBeWornTogether`). Every key handler reads its clicks and then checks
  its own charm is worn, so a press does one thing. The Controls screen only marks a conflict when one of two
  keys has been changed from its default, so shared defaults show no red. If a notch cost ever lets two of a group
  fit together, give one of them its own key.
- Every mapping on a pressed key fires (`KeyMapping.MAP` holds a list), so a new key must also avoid vanilla defaults.
  Vanilla (SDL scancodes) uses: W A S D E F Q R T O P L G, Tab, `/`, 1-9, F1-F11, C and X (creative hotbar save and load,
  only with a number held in creative, so **C and X are used here knowing that**). Xaero uses B U Z Y M, `]`, right
  shift, keypad +. Free of both: H I J K N V (all now used). Don't use `[ ] ; ' .`: they move on other keyboard layouts.
- Left Alt is avoided (it drags the window on many Linux desktops) and so is Caps Lock.
- A client that already saved an old default in `options.txt` keeps it until reset in Controls ("Reset" on each key).
  Old defaults: R One Shot, N Enderman, `.` morph, `[` brush, `;` `'` portals, C zoom, I slam, V grab, J phase.

**Commands** (need the `/give` permission level): `/charms remove all|<charm> <players>` takes charms away; `/charms viltrumite reset|release` (see The Viltrumite); `/charms add <charm> [players]` puts one in the collection (names as players see them: `magnet`, `one_shot`, `double_jump`, `dream_luck`, `the_rival`); `/charms add all [players]` gives every charm (the 21 qualifying ones already Pure), every fragment
and all notches, for testing.

**Gamerules:** `randywinterclassic26:one_shot_griefing` (default true: the beam destroys blocks and objects),
`randywinterclassic26:viltrumite_griefing` (default true: Shrimp flight and impacts break
terrain) and `randywinterclassic26:explosive_arrow_griefing` (default false).

## Shrimp Fragments and advancements
- **Fragments** (`charm/ShrimpFragments`): head (Ender Dragon), shell (Wither), legs (Warden), tail (Elder
  Guardian). **Never items in play**; each is a permanent per-player unlock (the registered items only supply
  names and icons), shown on the bottom row of the Charms menu, followed by an arrow and the Shrimp Charm.
- **Everyone** who damaged a boss gets its fragment when it dies, once per player. Pets' damage counts for their
  owner. Exploding beds and respawn anchors count for whoever used them (their damage names no attacker, so
  `BedBlockMixin`/`RespawnAnchorBlockMixin` note the player). Offline damagers get theirs on return.
- Getting one plays a Totem-of-Undying-style animation (`FragmentAnimation`, `FragmentPayload`).
- **Advancements** (`CharmAdvancements`, datagen `ModAdvancementProvider`): one per charm, one for a first
  fragment, one for every charm. Criteria are `impossible`; code awards them on learn, on fragment grant and on join.

## Map mods (Xaero's)
- **Xaero's Minimap crashed the client on its waypoint keys (B, U) for anyone without the Super Map** (user, 2026-12-21; `ClassCastException: Gui cannot be cast to Minecraft`). Cause: with the "No Waypoints" lock on, Xaero's own `Gui.setScreen` mixin swaps the screen for null and casts the Gui to a Minecraft. Fixed by `XaeroLockedScreenMixin` (priority 500, runs first): it cancels the two waypoint screens (by class name) while the lock is on and shows "Waypoints need the Super Map Charm". Reproduced and fixed in `DedicatedServerClientTest`. Not Sodium's fault. If another Xaero screen ever gets locked the same way, add its class to `WAYPOINT_SCREENS`.
- **Xaero's Minimap and World Map are required**, on the server and every client.
  All Rights Reserved: link to the official downloads, never bundle or repackage them. XaeroLib is inside their jars.
- The Map Charms work by giving Xaero's own "No Minimap / World Map / Radar / Waypoints / Cave Maps" effects to
  survival players who haven't unlocked that feature (re-applied every tick, since milk and death strip effects).
  Nothing compiles against Xaero; the effects are looked up by name.
- **Keep Xaero's "everyone tracks everyone" off** (its default) and add no party mods: shared positions bypass the
  radar lock and the Shroud Charm.
- `XaeroWaypointTeleportMixin` also targets Xaero by name (`WaypointTeleport.teleportToWaypoint`, which both its
  waypoint screen and world map call) and reads waypoints by reflection; the server trusts the sent coordinates.
- `XaeroRadarMixin` targets a Xaero class by name. If an update moves it, the client fails to start (on purpose).
- Xaero's library only finishes loading on a dedicated server or client, so the test mod does it for the headless
  test server (`XaeroTestSetup`).
- After updating Xaero, run the client gametest and look at screenshots 10 to 13.

## Deploying (what the user was told)
- `./gradlew build` → `build/libs/randywinterclassic26-1.3.6.jar` (not the `-sources` jar).
- After any change, the server and every client need the new jar. Bump `version` in `gradle.properties` for each
  release so the file names differ, and tell the user to redistribute the jar.
- Server **and** every client need four jars in `mods`: this mod, Fabric API, Xaero's Minimap, Xaero's World Map,
  at the versions above. Fabric Loader must be **0.20.1 or later**, or the game lists every mod as incompatible.
  In the vanilla launcher, rerun the Fabric installer and pick the new profile; in Prism Launcher, instance →
  Edit → Version → Fabric Loader → Change Version.
- Server: Java 25, the Fabric server launcher for 26.4.1, `eula=true`, and **`allow-flight=true`** in
  `server.properties`. The mod itself no longer needs it (a grab resets the victim's anti-fly counter), but the
  user was told to set it; it also stops vanilla kicking players who use fly hacks, so either choice is fine.
- The server's whitelist is **on by default** in 26.4 (`white-list=true`).

## Known issues and open items
**Known, not fixed**
- With the recipe book open and a GUI narrower than 448 px, the satchel panel clips a little. Fine at 1080p.

**Not tested**
- Two real clients together; a real dedicated server with the built jar (relog is only simulated in tests); the
  client-side fix that resets flight state after respawn, for slam.

**Settled**
- Giant + Reach stacking is fine.
- **The Legendaries are done** (user, 2026-12-19): five in total (Phoenix, One Shot, The Rival, Icarus', Enderman),
  no more planned. The Shrimp Charm used to name them; since 2026-12-21 it needs every other charm instead.
- Beds and anchors count toward boss fragments; One Shot spares dropped items and XP orbs.
- Removed: the middle tier of each family (the plain Mining, Luck, Strength, Resistance, Health, Map and Satchel
  Charms). Saved collections skip the old ids.
- Rejected: a Dragon Egg Shrimp recipe (so only one could exist on the server).

## Design history (don't bring these back)
- Early names were "Emblem" and "Totem"; renamed to Charm.
- The Charm Workstation block: removed; crafting moved into the menu.
- A three-charm speedster family: replaced by the single Legendary, The Rival ("like prime Flash").
- The Homeward and Trader charms: removed.
- The inventory's charm slot and Charms button: removed.
- "Heartbeam" became One Shot, which destroys any matter and lasts a shorter time.
- "Wings" became Double Jump.
- Icarus first had a flight time limit; now only the height limit, lowered to just above the clouds.
- The Shrimp Charm was buffed hugely: "like prime Conquest".
- Stated preferences: cooldowns and Viltrumite abilities shown on screen; all keys rebindable; short tooltips
  (lines wrap; keep perks brief); no swinging arms and legs while a Viltrumite or Icarus flies; every charm has
  original icon art, never a vanilla item's; charms in a family have similar icons (user, 2026-12-20: the upper one
  reuses the lower one's shape in new colours; Tiny and Giant share the mushroom; **exception, user 2026-12-21: Dream Luck is a lime hood with a white smiley mask, not a clover**, so it no longer matches Lucky); Giant scales speed and reach with size but not strength or health
  (its flat bonuses are a separate trade-off); Reach strongly multiplicative.

## Code map
**Entry points:** `RandyWinterClassic26` (main; init order: ModItems, CharmRecipe, Charm, then each power's
`init()`), `client/RandyWinterClassic26Client`, and `client/RandyWinterClassic26DataGenerator` (datagen
entrypoint, in src/client).

**src/main/java/.../randywinterclassic26**
- `charm/Charm` holds the core charm state (see Saved data).
  - API: `collection/owns/learn/forget/has`, `equipped/isWearing/displayed`,
    `checkEquip → EquipResult {OK, NOT_OWNED, ALREADY_EQUIPPED, SAME_FAMILY, NO_NOTCHES, FULL}`,
    `canEquip/equip/unequip/toggle`, `capacity/spentNotchItems/remainingNotchItems/tryUnlockNotch/cost/usedNotches`, `family`,
    `isTreasure`, `openMenu`.
  - A server tick runs `enforceLoadout`: it takes off equipped charms that aren't owned, duplicate a family or go
    over budget; they stay in the collection. It then reconciles attribute modifiers against the attributes
    themselves (ids suffixed `_charm`). They are **permanent** (saved with the player).
- `charm/CharmItem`: rarity, `wornModifiers` (deliberately *not* the vanilla attribute component, so holding
  it gives nothing), perk tooltip keys (keys ending `.hint` render dark grey; at most 4 stat lines), and `use()`,
  which learns the charm. `charm/CharmRarity` (colour + notches), `charm/RarityItem` (marker for treasure items),
  `charm/CharmAdvancements`, `charm/ShrimpFragments`.
- Pure recipes are `CharmRecipe`s with `pure=true`: `CharmRecipe.all` returns only the ordinary 58, `allPure`/`pureFor` the 21 pure ones; both kinds go to clients in `CharmRecipesPayload` (`CharmRecipesClient.pureRecipeFor`).
- `charm/CharmMenu`: the Charms menu. It has **no slots**. Buttons `unlockButton(0..7)` unlock a notch with that item;
  `toggleButton(i) = 100 + i` (i = index into `ModItems.CHARMS`) crafts the charm if unowned, otherwise toggles
  it. It overrides `broadcastChanges` to also sync `player.inventoryMenu`: the server only syncs the open menu's
  slots, so without this the client's inventory goes stale while the menu is open.
- `recipe/CharmRecipe`: custom recipe type and serializer `randywinterclassic26:charm`.
  - Fields: `ShapedRecipePattern pattern`, `Item result`, `List<Item> requires` (charms or fragments). The Shrimp
    recipe has no pattern.
  - `isSpecial()=true` and `NOT_PLACEABLE`, so it stays out of the vanilla recipe book; the crafting table never
    uses it.
  - `findIngredients(inventory)` maps each pattern cell to an inventory slot, or `EMPTY_CELL`/`MISSING`; the most
    specific ingredients choose first. Shared by server and client.
  - Also `canCraft(player)`, `craft(ServerPlayer)` (takes the items, learns the charm, plays sounds, shows an
    overlay message), `missingCharm`, `forCharm(server, item)`, `all(server)`.
  - Every recipe is sent to clients in `CharmRecipesPayload` on join and datapack reload, because vanilla only
    syncs recipe-book recipes.
- `item/ModItems`: every item, `CHARMS` (menu order: sorted by rarity), the `Stats` helper (modifier ids `<charm>_<name>`), and the
  creative tab entries. `item/ShrimpFragmentItem`.
- `power/*`: one class per power (see the table), plus `Cooldowns` and `CharmTools` (builds the "virtual tool"
  block drops are computed with, so charms add Silk Touch or Fortune without touching the real tool).
  `ViltrumitePower.legendary(...)` wraps damage that ignores Viltrumite toughness.
- `mixin/*` (registered in `randywinterclassic26.mixins.json`; each class's doc comment says what it is for),
  `command/CharmsCommand`, `network/*`.

**src/client**
- `charms/CharmScreen` (176 x 223, layout constants at the top; Hollow Knight style; **a "Pure (n/5)" label and five pure-only slots at y=46, right-aligned, under the equipped row; everything below moved down 20 px and the scroll window shrank to 90 px**; a Pure charm gets a pale wash; shift + left click purifies, `pureSlotCentre(i)` is for tests): "Equipped (n/9)" label and nine
  slots (y=27), "Notches (n left)" label, and nine pips (free = bright, used = the rarity colour of the charm using
  it, locked = a slot with an unused unlock item, green or red frame, clickable), a divider, then the collection in a **scrolling window** (y=74, 108 px,
  mouse wheel, thin scrollbar on the right border) with **a section per rarity** (colour swatch, name, count) and each
  charm showing its notch cost in the corner. The bottom row is the label "Shrimp", the four fragments, an arrow, and
  the Shrimp Charm (not in the grid). The title row shows the collection count, or the combat-lock countdown in red.
  `centreOf(charm)` and `pipCentre(i)` give click positions (the client test uses them).
  - Unowned charms are greyed out, equipped ones get a gold frame, hovered ones a white highlight.
  - The tooltip ends with an action line: click to craft, missing ingredients, needs X, click to equip, click to
    take off, or the reason it won't fit.
  - A recipe panel beside the window shows the 3×3 grid, missing ingredients tinted red, tag ingredients cycling
    every second, and long requirement lists as icons.
  - **Only left clicks act.** The background is pieced together from vanilla's chest texture.
- `charms/CharmsClient` (screen + K), `charms/CharmRecipesClient` (synced recipes), `charms/FragmentAnimation`.
- `InventoryExtras` (the Charms button, always, and the ender chest button), `SatchelPanel`, `EndermanAndGuide`, `CharmKeys`.
- `flight/*` (Viltrumite flight, moves, Superman pose), `speed/RivalClient`, `beam/HeartbeamClient` (particles
  drawn locally; `FIRST_PERSON_GAP` keeps them out of your face), `zoom/ZoomClient`.
- `hud/CooldownHud` (bottom-right timers for worn charms with cooldowns), `hud/CharmHud` (Satiety, Infinity).
- `render/CharmLayer`, `render/IcarusWingsLayer`, `render/DroppedCharmEffects`.
- `mixin/*` (`src/client/resources/randywinterclassic26.client.mixins.json`).
- **Movement is client-authoritative in Minecraft**, so flight, running and double jumps are simulated on the
  client, and the server validates or is told (see payloads). The server ignores some movement checks for a
  singleplayer host, so the client gametest doesn't exercise them.
- `datagen/`: `ModRecipeProvider` (`this.charm(item)` → `CharmRecipeBuilder`, with
  `pattern/define(char, item or tag)/requires(charm)/save`; output
  `data/randywinterclassic26/recipe/charm/<id>.json`), `ModModelProvider` (flat item models),
  `ModEnglishLangProvider` (**all** text), `ModAdvancementProvider`, `ModDamageTypeProvider` and
  `ModDamageTagProvider` (One Shot's damage type, which bypasses armor, shields and enchantments).

**Resources:** textures in `src/main/resources/assets/randywinterclassic26/textures/` (item: every charm and
fragment has its own 16x16 art, `item/<id>.png`; gui sprite: `container/slot/charm`) and `icon.png`. Generated
output goes to `src/main/generated` and is committed. If a provider stops producing a file, delete
`src/main/generated` before `runDatagen` so stale files don't linger.

## Saved data and networking
**Fabric data attachments** (all on players unless noted)
| Id | Holds | Notes |
|---|---|---|
| `notches` | unlocked notches | persistent, copyOnDeath, synced to owner |
| `notch_items` | unlock items already spent | persistent, copyOnDeath, synced to owner |
| `charm_collection` | crafted charms | persistent, copyOnDeath, synced to owner; unknown ids are skipped |
| `equipped_charms` | worn charms | persistent, copyOnDeath, synced to everyone |
| `shrimp_fragments`, `owed_fragments`, `boss_damagers` | fragment progress, grants owed to offline players, who hurt a boss | `ShrimpFragments` |
| `phoenix_ready_at`, `heartbeam_ready_at`, `enderman_ready_at`, `ironclad_ready_at`, `toothbrush_ready_at`, `morph_ready_at`, `punch_ready_at`, `grab_ready_at`, `slam_ready_at` | cooldown end (game time) | survive death and relog (`Cooldowns`) |
| `pure_charms` | charms made Pure (subset of the collection) | persistent, copyOnDeath, synced to everyone |
| `satchel` | 54 satchel stacks | only the first N usable |
| `saved_experience` | XP set aside by Infinity | |
| `charm_flying` | was flying at save time | restores flight on relog |
| `icarus_mend`, `icarus_state` | broken-wing timer and state | |
| `phasing`, `phase_used` | The Rival | phasing ends on logout, so nobody logs in inside a wall |
| `portals` (world saved data `PortalData`, not an attachment) | every owner's blue and orange portal (dimension, position, face, height) | the server's data storage, loaded at first use |
| `may_smash` | whether this Viltrumite may break blocks | so the client doesn't predict breaking |

**Payloads** (`network/`): client → server: `OpenCharmsPayload`, `OpenEnderChestPayload`, `DoubleJumpPayload`,
`FireBeamPayload`, `TeleportPayload`, `RivalPayload`, `ViltrumiteMovePayload`, `SmashBlocksPayload`,
`ImpactPayload`. Server → client: `TabCharmsPayload`, `FallShowPayload`, `CharmRecipesPayload`, `BeamPayload`, `FragmentPayload`. The server must
re-check the charm and cooldown for every client request.

## Adding a charm (checklist)
1. Register it in `ModItems` (rarity, Stats, perk keys).
2. Add it to `ModItems.CHARMS` (the list sorts itself by rarity; the Shrimp Charm is Mythic so stays last).
3. Write the power code and mixins if needed; register mixins in the right json and the power's `init()` in
   `RandyWinterClassic26`.
4. Draw its icon (16x16, dark outline; families share a motif, Super tiers sparkle), add a model in
   ModModelProvider, a name and perk text in ModEnglishLangProvider, and a recipe in ModRecipeProvider.
5. Run `runDatagen`.
6. Add gametests (and list any new test class in the test `fabric.mod.json`).
7. Check the test that expects every charm to have a recipe
   (`CraftingTests.charmsCantBeMadeAtACraftingTable`), and the collection count in the client test.
8. The menu scrolls, so no height changes; still look at the menu screenshots.
9. **Stacking (user, 2026-12-21): charms that can be worn together must work together.** Check the new charm against those it can share a loadout with (notch maths: two Epics fit, a Legendary fits only with Rare or lower; one per family), add a test in `StackingTests`, and ask the user when the right combined behaviour is unclear. Checked so far: Homing + Explosive Arrow, Infinity + Keepsake, Keepsake + Satchel, Veinminer + Super Mining, Silk Touch + Fortune, Hearth + Sprinter, Wisdom + Infinity.
10. Every new charm is automatically one of the "every other charm" the Shrimp recipe needs. Update this file.

## Testing
- **Server gametests** live in `src/gametest`, a separate source set and test mod `randywinterclassic26-test`
  (`src/gametest/resources/fabric.mod.json` lists every test class as a `fabric-gametest` entrypoint).
  - `./gradlew build` runs them (Loom hooks `runGameTest` into `check`), as does `./gradlew runGameTest`.
  - 215 tests (the old count said 135), in Discord, Notch, PureCharm (incl. advancements, relog/death, Keepsake, satchel, key-conflict guard), ArmorOff, FlightSound, Crafting, DoubleJump, Map, Combat, CommonCharm, EdgeCase, MiningAndLoot, Movement,
    Icarus, Viltrumite, Rival, Projectile, OneShot, Boss, Keepsake, UtilityCharm, Size, EndermanAndGuide,
    Treasure, Audit (relog, respawn, adventure, teams, logging out mid-power) and Sweep (every charm through
    relog/respawn/removal; random-click duplication checks) classes, all named `<Name>Tests`.
  - **`LoadoutSweepTests`** wears every legal pair of charms (about 1,500, in six parallel slices) and 200 random full loadouts, exercising each (damage, XP, full inventory, mining, hunger, double jump) and taking it off: nothing may throw, the charms must stay on, and every attribute must return to its starting value (catches modifier leaks). **`StackingTests`** checks the pairs whose powers really interact (see Adding a charm, step 9). A sweep must only touch its own `helper.getBounds()`: tests in a batch run in parallel in one level.
  - `DedicatedServerClientTest` (a third client gametest): the real client joins a real dedicated server (`createServer()`), slams three times (timing the server work: 7 to 56 ms, about 400 to 560 item entities left), teleports as Enderman with the Super Map, and presses Xaero's B key. It also presses Xaero's B and U keys without the Super Map (the crash below). It does not load Sodium or other mods.
  - `CharmsUiClientTest` also has `menuEdgeCases` (real mouse: wheel scrolling clamped at both ends, right clicks ignored, a charm that doesn't fit stays off, locked and unaffordable notches, an uncraftable charm, exactly one diamond per unlock, the combat lock, Escape) and the inventory Charms button; assertions throw and print `UI-SCENE-FAILED`.
  - `CharmsUiClientTest` also has `comboScenes` (Hat + Invisibility, Prop + Invisibility, two Epics on the chest, Giant + Reach, Tiny + Hat, Necromancer beside a zombie and skeleton, Satiety + Hearth + Infinity HUD, nine Commons and an archer loadout in the menu): last run showed nothing wrong.
  - Look for "All N required tests passed" or "failed at" in the output.
  - **Check that a new test fails without its fix**, and passes with it.
  - If a test only fails sometimes, run `runGameTest` 15 or more times in a row (about 25 s each) and put
    diagnostics in the assert message. Every rare failure so far had a real cause: event ordering, the test
    framework running a step twice, a respawn teleporting the wrong player, or random drops with too small a sample.
  - Anything random (Fortune, chance-based perks) needs a sample large enough that failing by luck is negligible.
- **`TestSupport`** helpers:
  - `survivalPlayer(helper)` and `player(helper, mode, pos)`: real fake players joined through `placeNewPlayer`
    with an EmbeddedChannel. They must get `ServerboundPlayerLoadedPacket`, or they're invulnerable.
  - `face(player, yaw)`: sets the head rotation too; aiming uses the head.
  - `equip(player, charms...)`: unlocks all notches, learns and equips each charm, and throws if one won't fit.
  - `rejoin(helper, player)`: a relog (disconnect, save, load into a new player object). It fires
    `ServerPlayerEvents.LEAVE`; Fabric's DISCONNECT event doesn't fire in tests.
  - `respawn(player, keepData, reason)`: a respawn as a real server does it. Never call `PlayerList.respawn` directly.
  - Also `unequipAll`, `remove(player)` (always call it at the end), `floor`, and `abs`.
- **Test environments** (`src/gametest/resources/data/randywinterclassic26-test/test_environment/`):
  `isolated` (projectiles that could hit a neighbouring test), `keep_inventory`, `arrow_griefing`, and
  `alone_<class>_<test name>` (a batch of one, for anything whose range reaches neighbouring tests: One Shot,
  Phoenix, bosses, area powers). A new `alone_` file is a copy of `isolated.json`. Structure `long_range`
  (9×6×24 stone floor) is for homing tests.
- **`LatestFeaturesClientTest`** (client, dedicated server): HUD charms, player list, One Shot charge and beam, the Viltrumite confirm clicks, the fall show as bystander and Viltrumite, the Pure Shrimp. It turns `ShrimpThrone.setEnforced(true)` on itself, as the test mod switches it off. All four client suites passed on 1.3.6 (2026-12-24); the boss bar needs a second client and is still unseen.
- **Client gametest** `test/client/CharmsClientTest`, run with `./gradlew runClientGameTest`; not part of build.
  It turns vsync off (a hidden window can otherwise drop to about 1 fps and time out). The session: plain
  inventory; K opens the menu; unlock a notch by clicking its pip; click to equip; craft a charm by clicking it;
  recipe preview; full loadout; fragment animation; Shrimp requirements; charm on the chest; cooldown HUD; One
  Shot; double jumps; map charms and the radar Shroud check; zoom; Icarus; Viltrumite flight, tunnelling and slam;
  water running; Satiety; satchel and the ender chest button (real mouse click), recipe book and creative
  layouts; Infinity; death trail; Tiny and Giant; The Rival; a dropped charm.
  - Screenshots go to `build/run/clientGameTest/screenshots/`. **A later `runGameTest` or `build` wipes them**, so
    copy them out first. Look at them: they've caught real bugs. ImageMagick (`magick`) is available for zooming
    and montages.
  - To close a server-backed screen in the test, call `client.player.closeContainer()`; `setScreen(null)` leaves
    the server's menu open and later steps fail.

## 26.4 API facts learned the hard way (verify anyway)
**Entities, damage and players**
- Entity types are `net.minecraft.world.entity.EntityTypes.X` (not `EntityType.X`).
- LivingEntity i-frames use `damageCooldownTime` (not `invulnerableTime`). Wait ~25 ticks between hits in tests.
  Don't zero it to force damage: it lets area hits stack.
- Food exhaustion carries over between measurements; use a fresh player per measurement.
- `PlayerList.respawn(ServerPlayer, boolean keepAllPlayerData, Entity.RemovalReason)` returns the *new* player.
- A respawned `ServerPlayer` takes the old entity id, and `Entity.equals` compares ids: a map keyed by the
  player silently treats the new one as the old.
- Fabric copies attachments to a respawned player in `ServerPlayerEvents.AFTER_RESPAWN` (default phase). A
  listener that reads them there must register in a later phase, or it works only when mod load order happens to.
- Survival players are grounded on login (`flying` cleared); see `ViltrumitePower.FLYING`.
- Saved modifiers must be permanent for max health to be back before health loads on relog.
- `ServerPlayer.teleportTo` resets the anti-fly counter; `connection.teleport` doesn't (call
  `connection.resetFlyingTicks()` when holding a player in the air). The gametest server allows flight, so it never
  sets `clientIsFloating` itself (see `ViltrumiteTests.grabbedPlayerIsNotKicked`).
- The gametest framework keeps scheduled steps in a hash map and adds to it while iterating, so scheduling from
  inside a step can occasionally run a step twice. Never call `helper.onEachTick` inside a step (register it at the
  top and switch it on with a flag). Many tests nest `runAfterDelay`; if one fails oddly and rarely, suspect this.
- Respawn test players with `TestSupport.respawn`: `PlayerList.respawn` leaves `connection.player` on the old
  player, so `teleportTo` on the new one moves the dead one.
- Gametest areas are walled by barrier blocks, which stop One Shot: things meant to be hit must be inside.
- Explosions from beds and anchors have no attacker (`DamageTypes.BAD_RESPAWN_POINT`).

**Items and blocks**
- `Items.LIGHTNING_ROD` (and other copper items) is a `WeatheringCopperCollection<Item>`: use
  `.weathering().unaffected()`. `Blocks.BED` and `Items.WOOL` are colour collections: `.red()`, `.black()`.
- `FlowingFluid.getSource()` takes no arguments. Block sound sets are `BlockSoundSets.STONE` (a ResourceKey).

**Menus, screens and input**
- `ContainerInput` replaces `ClickType`. `Slot` constructors take a `Slot.Section`.
- Left mouse button is `InputConstants.MOUSE_BUTTON_LEFT = 1` (**not 0**); `MouseButtonEvent.isLeftMouse()`.
- A container screen's slot groups hit-test as one rectangle around all their slots (armor + offhand covers x 8-93).
  A widget added inside one never gets clicks (Fabric appends it after them), so keep
  inventory buttons clear of them.
- Screen drawing goes through `GuiGraphicsExtractor`: `item`, `blitSprite(GuiPipeline.TEXTURED, ...)`, `fill`,
  `text`, and `nextStratum()` to draw above items. Screen methods are `extractBackground`/`extractLabels`.
- Container screens find the hovered slot via `SlotWidget`s (`getHoveredSlot()`).
- `ServerPlayer` ticks `containerMenu.broadcastChanges()` only, not `inventoryMenu` (see CharmMenu).
- Client: `ClientPacketListener.handleContainerSetSlot` applies container-id-0 packets to the inventory whatever
  menu is open.
- Client-side static state (flight, running) must be reset when the player object changes (respawn, new world).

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
