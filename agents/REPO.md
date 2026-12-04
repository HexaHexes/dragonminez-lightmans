# Repo rules - dragonminez-lightmans

Repo-specific rules and notes. The org-wide `AGENTS.md` beside this file is
maintained in [`neoforge-mod-template`](https://github.com/HexaHexes/neoforge-mod-template)
and pulled in verbatim - **never hand-edit it.** Everything in this file is this
repo's own and is edited freely; keep it aligned with the org rules rather than
restating them.

**Repo:** `HexaHexes/dragonminez-lightmans` - **Mod ID:** `dragonminez_lightmans` - **Branch:** `forge-1.20.1` (the loader line; this is the default branch - no `main`)
**Platform:** Minecraft 1.20.1 / Forge 47.4.18 / JDK 17 toolchain (Gradle runs on 21) - **Jar:** `build/libs/dragonminez_lightmans-forge-1.20.1-<version>.jar`

Bridges DragonMine Z and DMZ Sparking with Lightman's Currency: emerald-side
trades pay in coin items, money displays as Zeni totals (Ƶ/CƵ/AƵ) behind a
default-on server toggle, and humanoid monsters drop Lightman's Currency
coins through LC's own tiered droplist (also behind a default-on toggle).

**Dependencies**
- Required: Minecraft 1.20.1, Forge 47.x, DragonMine Z 2.2+ (`maven.modrinth:dragonminez`), DMZ Sparking 1.5+ (`curse.maven:dmzsparking-1663613`), Lightman's Currency 1.20.1-2.3+ (`curse.maven:lightmans-currency-472521`). All three are mandatory in `mods.toml` - the mod cannot run without them - but the jar never embeds them (`compileOnly` only).
- No optional dependencies: there is no behaviour without the required set.
- **Pin discipline:** DMZ pins to the Modrinth version id `GTkzwpju` (1.20.1-2.2.1, the DBA pack build). Lightman's Currency pins to Curse file `9048567` (1.20.1-2.3.0.6) - that file's SHA1 matches the pack jar; `9048585` is a DIFFERENT build of the same version string and must never be substituted. DMZ Sparking pins to Curse file `9657085` (1.5.1).

**Test:** `./gradlew runGameTestServer` - `SmokeGameTests` (4 tests: this mod + each of the three required mods loaded). `expectedTests = 4`
in `build.gradle` must match the `@GameTest` count across the gametest source set.
The run stages DMZ plus its three mandatory deps (geckolib, curios,
terrablender), DMZ Sparking (hard-requires dragonminez only) and Lightman's
Currency (no mandatory deps of its own) - the exact mod graph the pack runs.

**Gotchas**
- The coin-drop integration registers a `DroplistConfigGenerator.registerEntityListener` in the mod constructor (before LC loads its config at `FMLCommonSetupEvent`). LC's saved config WINS over listener defaults: an existing `lightmanscurrency-common.txt` with a populated `[loot.entities.lists]` section will not absorb the new defaults - existing installs must delete that section (or add the entities by hand), fresh installs seed automatically. Document this in the release notes for issue #3.
- The humanoid-only gate (`humanoidDropsOnly`, default on) cannot live in LC's config lists - they express membership ("T3=[...]"), not exclusion - so it is a source-scoped mixin into LC's drop funnel (`LootManager.onEntityDeath`) that early-returns for untagged entity types while the toggle is on. The roster is the entity-type tag `#dragonminez_lightmans:coin_drop_humanoids` (vanilla + DMZ + Sparking defaults, datapack-overridable).
- Trade conversion is source-scoped mixins, never a global `MerchantOffer` funnel: DMZ's `NamekVillagerEntity$CustomTrade.createOffer`, `CapsuleCorpMapTrade`, `DemonVillagersEntity$BugTrade` and Sparking's `Trade.build(Offer, int)` (both `give` and `get` sides). The precedent bridge is `HexaHexes/lightmans-tensura` (`MerchantOfferMixin`, `StackConversion`, `CoinMap`).
- The production jar is SRG-reobfuscated (`reobfJar`), so mixins carry a refmap (`dragonminez_lightmans.refmap.json`) and `mixin.env.remapRefMap` properties in every run - the forge-line divergence from docs/mixin-rules.md's NeoForge-scoped no-refmap rule.
- Client-array mixins load nowhere in CI (gametests run a dedicated server): never `@Shadow` inherited Minecraft members, and launch `runClient` once before a release - full rules in `docs/mixin-rules.md`.
- No server config exists yet. Two default-on toggles land later: `zeniNaming` (issue #2) and `humanoidDropsOnly` (issue #3), both in `dragonminez_lightmans-server.toml` - whichever issue lands first registers the file, the other adds its key. When it does: add its `world/serverconfig/dragonminez_lightmans-server.toml` to the `runGameTestServer` `doFirst` deletes and register the night-config watch removal in `GameTestServerFixes` (neoforge-mod-template#116 lost-update race) - both are already called out in those files.
