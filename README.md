# Everbound Core 0.5.1

Everbound Core is the separately installed shared foundation for the Everbound SMP mods. It targets Minecraft Java 1.21.11, Fabric Loader 0.19.2 or later, Fabric API, Cardinal Components API 7.3.1 or later (base and entity modules), and Java 21 or later. The supplied development mappings are Yarn 1.21.11+build.5; Loom 1.14.10 requires Gradle 9.2 or newer.

## Installation

1. Install **Minecraft Java 1.21.11**, Fabric Loader **0.19.2 or later**, and **Java 21 or later**. Use Fabric builds of dependencies compatible with Minecraft 1.21.11. All 14 suite projects target this Minecraft version and require Fabric API; choose Fabric API **0.141.4+1.21.11 or later** for Adventure and Survival.
2. Install **Everbound Core 0.5.1** as a separate, unshaded mod alongside the suite modules. All linked modules except standalone Bestiary use Core; Magic is linked to Core even though its own Fabric metadata does not require it. Install mutually compatible suite versions and check each module's metadata for additional constraints.
3. Core requires **owo-lib 0.13.0 or later** and **Cardinal Components API base and entity 7.3.1 or later**. Install the appropriate compatible dependency JARs (a distribution may provide both Cardinal modules). Other suite modules require owo-lib, Cardinal Components and/or GeckoLib as applicable; Adventure and World specify **GeckoLib 5.4.0 or later**, while Social requires **5.4.5 or later**. When Social is installed, use a compatible GeckoLib version at least 5.4.5. Check each installed module's dependencies; do not assume every module needs every library.
4. For single-player, put the selected suite mod JARs and their required dependency JARs in the client's `mods` folder. For a dedicated server, install Core and the selected suite modules and their dependencies on the server **and** matching client-side installations for all players; restart after changes. Use matching suite and compatible library versions on both sides.
5. When creating a new world for the suite, select the **Everbound** world preset if it is available in the installed world-generation module. A preset is selected at world creation, not by installing Core alone.

Kodari's `manifest.kod` lists third-party libraries for its download pipeline; linked Kodari projects are separate installations and must **not** be added to it. If a download includes dependencies, install the included JARs as separate mods rather than assuming they are shaded into Core; avoid installing duplicate versions.

The published [owo-lib 0.13.0 for 1.21.11 metadata](https://github.com/wisp-forest/owo-lib/blob/0.13.0%2B1.21.11/src/main/resources/fabric.mod.json) identifies the mod as `owo` and provides `owo-lib` as an additional Loader ID. Thus the suite's `owo` (Social and Games) and `owo-lib` declarations resolve against that release's metadata; this is not a claim about every other owo-lib release. Metadata and builds alone do not establish in-game or multiplayer compatibility.

## Survivor skill tree

Press **K** in a world to open the illustrated, scrollable skill tree; the key can be changed in Minecraft's controls. Earn one point for every five credited living-entity kills, up to three points at 15 kills. Previous credited kills count immediately. Separately, breaking mature crop blocks in survival mode earns one point per ten crops, up to three points at 30 crops; the screen shows progress to the next harvest point. Either source can fund any skill, and each unlock costs one point permanently.

The combat branch begins with **Vitality** (heal one heart on a credited kill); it unlocks **Momentum** (Speed I for eight seconds on a credited kill) and **Sustenance** (one tick of Saturation on a credited kill). The gathering branch offers **Miner** (Haste I for six seconds after breaking overworld or Nether base stone) and **Forager** (restore one food point after breaking a mature crop); Miner unlocks **Spelunker** (Night Vision for twelve seconds after breaking base stone). Gathering effects and harvest progress require survival mode and a successful player block break. Harvests are vanilla `CropBlock` blocks at maturity; base stone uses the vanilla overworld and Nether base-stone tags, not all ores or blocks. Effects begin after purchase and follow vanilla status-effect stacking.

The server checks points, prerequisites and duplicate unlocks. The GUI sends `/everbound_skill` followed by `vitality`, `momentum`, `sustenance`, `miner`, `forager` or `spelunker`; typing a command cannot bypass the checks. Unlocks and harvest progress use existing Core progression tracks, copied on death, saved per player and synchronized to their owner. Existing unlocks, kills, other tracks and reward claims remain intact; older saves start with zero harvest progress. The display can briefly show defaults while awaiting synchronization. Credited kills include players and farmed mobs, and replanted mature crops can be harvested repeatedly: anti-farming and anti-automation protections are not implemented. Skills cannot be reset; additional trees, ranks, configurable costs and unlock animations are not implemented. Core 0.3.0 APIs and interoperability entrypoints remain available.

## Shared API

`ProgressionComponents.PROGRESSION.get(player)` provides per-player level, experience, kills and deaths. Defaults are level 1 and zero for the other values. The server owns mutations; setters and record methods reject client-side calls. Data is saved with the player, copied on death and synced only to its owner on join, respawn and mutation. Client values are defaults until the first sync. Kills count living entities whose fatal damage source names the player as attacker, excluding self-kills; deaths count player deaths. Indirect or environmental deaths without a player attacker do not credit a kill.

Level and experience are independent stored values: there is no experience curve, automatic experience reward, level-up or vanilla XP integration for those fields. The Survivor tree uses credited kills separately. Companion mods can apply their own rules on the server. APIs and save format may change before 1.0.

### Classpath-independent progression snapshot (v1)

Core 0.5.1 provides the Fabric Loader capability `everbound_core_progression_snapshot_v1`. Consumers should require both `"everbound_core": ">=0.5.1"` and `"everbound_core_progression_snapshot_v1": "*"` in their `fabric.mod.json` dependencies, and install Core separately on server and clients. The capability is a Loader `provides` alias, not a separate mod or a Java API. It distinguishes this build from older 0.5.0 jars; use `*` for the capability and the Core dependency for version constraints.

Discover exactly one `everbound_core:progression_snapshot_v1` provider after initialization with `FabricLoader.getInstance().getEntrypoints("everbound_core:progression_snapshot_v1", Function.class)` and cast it to `Function<Map<String, Object>, Map<String, Object>>` as in the track example below. Call it on the logical server thread with `Map.of("player", player)`, where `player` is the current `ServerPlayerEntity`. It returns an immutable snapshot with `level` (`Integer`) and `experience`, `kills`, `deaths` (`Long`). Missing or wrong player types throw `IllegalArgumentException`. No operation key is required; extra keys are ignored. The bridge only checks the player type, not thread ownership or authorization. It is read-only, uses the existing individual component and does not alter persistence, synchronization or other APIs. Do not pass a client player or rely on this as a client-side sync API. Runtime and multiplayer integration have not been validated.

The same component also stores independent namespaced tracks for companion mods. For example, Combat can use `Identifier.of("everbound_combat", "sword")` and read `progression.track(id)` or atomically update it on the server with `progression.setTrack(id, new ProgressionTrack(level, progress))`. A missing track starts at level 0 with 0 progress. Track levels range from 0 to 50; progress is a nonnegative count toward the next level and must be 0 at level 50. Setting a track back to its initial state removes its saved entry. Track updates use the existing player persistence, respawn copy and owner-only synchronization; old saves retain their original level, experience and statistics and start with empty tracks. Other mods should use their own identifier namespace to avoid collisions.

Tracks store values only: each consuming mod must define its own progress units, thresholds, level-up and overflow rules and perform updates on the server. There is no built-in mastery curve, automatic advancement or weapon-category registry yet.

### Classpath-independent track interoperability (v1)

For mods unable to compile against Core's classes, Fabric Loader exposes the entrypoint `everbound_core:progression_tracks_v1` as a JDK `Function<Map<String, Object>, Map<String, Object>>`. Declare `"everbound_core": "*"` in the consuming mod's `fabric.mod.json` dependencies and install Core separately on server and clients. Discover it after mod initialization; require exactly one provider and fail clearly if absent or duplicated. No Core classes, CCA classes, reflection, or copied storage are needed in the consumer:

```java
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerPlayerEntity;

// In a method called after initialization, on the server thread:
List<Function> providers = FabricLoader.getInstance().getEntrypoints(
        "everbound_core:progression_tracks_v1", Function.class);
if (providers.size() != 1) throw new IllegalStateException("Expected exactly one Core track provider");
@SuppressWarnings("unchecked")
Function<Map<String, Object>, Map<String, Object>> tracks =
        (Function<Map<String, Object>, Map<String, Object>>) (Function<?, ?>) providers.get(0);
// player is the actual ServerPlayerEntity supplied by a server event.
Map<String, Object> current = tracks.apply(Map.of(
        "operation", "get", "player", player, "track", "everbound_combat:sword"));
int level = (Integer) current.get("level");
long progress = (Long) current.get("progress");
tracks.apply(Map.of("operation", "set", "player", player,
        "track", "everbound_combat:sword", "level", level, "progress", progress));
```

The request keys are `operation` (`String`, exactly `get` or `set`), `player` (actual `ServerPlayerEntity`), and `track` (valid explicitly namespaced identifier `String`). `set` additionally requires `level` (`Integer`, 0–50) and `progress` (`Long`, nonnegative, and zero at level 50); use `0L`, not `0`, for a long. Both operations return a snapshot map containing `level` (`Integer`) and `progress` (`Long`). Missing tracks return 0 and 0L. Invalid requests, identifiers or values throw; no values are changed on validation failure. `set` replaces the entire track, including resetting it with 0/0L, and returns the resulting snapshot. It delegates to the existing component, with the same persistence, respawn copying and owner-only sync; no save migration is needed.

Both calls must run on the logical server thread with the current server player; the entrypoint rejects client players but does not enforce thread ownership. The consuming mod must validate gameplay authorization, perform read/modify/write without yielding on that thread, and define advancement rules; the function is not an atomic increment or client-access API. Treat the map as immutable and do not rely on extra keys or implementation classes. This is a versioned interoperability contract, not a fix for the direct Core compile classpath. Runtime integration has not yet been validated.

### Individual reward ledger

The existing player component also stores reward claims independently per player, persists them across reconnects and death, and synchronizes them only to their owner. Old saves start with no claims; progression and tracks are unchanged. Use stable, namespaced identifiers for both a reward entitlement and its selected choice. A fixed reward can use a single choice identifier; mutually exclusive options must share the same reward identifier.

On the server thread, validate the player's eligibility and the selected choice in the calling mod, then call `progression.tryClaimReward(rewardId, choiceId)`. It returns true only for the first claim for that player and reward ID; a different choice, repeated request, or claim after retraction returns false. `progression.rewardClaim(rewardId)` returns an `Optional<RewardClaim>` with `choiceId()` and `retracted()`. Client copies are read-only and initially empty until synchronization; never trust client-provided eligibility or choice IDs.

Retraction is opt-in in the calling mod: check its restrictions and charge any cost on the server, then call `tryRetractReward(rewardId)`. It returns false for a missing or already retracted claim. Retraction keeps a permanent tombstone and the original choice, preventing re-claim or replacement; it does not itself remove items, undo effects, charge costs, or permit reselection. Callers must not expose an unrestricted retraction request, and should verify the active claim before charging. Server-thread operations must be serialized by the caller.

This is a claim ledger, not a reward delivery or transaction system. Calling mods define entitlements, allowed choices, eligibility, costs, effects and retraction rules. A successful claim does not grant anything automatically, and recording a claim, charging a cost, granting or removing an item, and saving player data are not an atomic or crash-safe transaction. A crash, exception, rollback or separate inventory/world save can lose or duplicate effects; do not promise exactly-once delivery. Integrators need their own reconciliation or idempotent fulfillment strategy, including handling retraction failures. Malformed saved ledger entries, including missing or empty IDs or choices, are ignored; a damaged entry can therefore cease to block a repeat claim. There is no administrative recovery or migration facility yet; retain backups and reconcile damaged saves before granting rewards.

### Classpath-independent reward ledger interoperability (v1)

Requires Everbound Core 0.2.0 or later, separately installed on server and clients; declare `"everbound_core": ">=0.2.0"` in the consuming mod's `fabric.mod.json` dependencies. Discover `everbound_core:reward_ledger_v1` through Fabric Loader after initialization, require exactly one provider, and fail clearly otherwise. Its type is `Function<Map<String, Object>, Map<String, Object>>`; no Core or Cardinal Components Java imports or reflection are needed.

```java
List<Function> providers = FabricLoader.getInstance().getEntrypoints(
        "everbound_core:reward_ledger_v1", Function.class);
if (providers.size() != 1) throw new IllegalStateException("Expected exactly one Core reward provider");
@SuppressWarnings("unchecked")
Function<Map<String, Object>, Map<String, Object>> rewards =
        (Function<Map<String, Object>, Map<String, Object>>) (Function<?, ?>) providers.get(0);
// On the server thread, with the current ServerPlayerEntity and validated eligibility/choice:
boolean claimed = (Boolean) rewards.apply(Map.of("operation", "claim", "player", player,
        "reward", "example:boss_reward", "choice", "example:choice_a")).get("changed");
Map<String, Object> state = rewards.apply(Map.of("operation", "get", "player", player,
        "reward", "example:boss_reward"));
```

Imports are `java.util.List`, `java.util.Map`, `java.util.function.Function`, and `net.fabricmc.loader.api.FabricLoader`; `player` is a `net.minecraft.server.network.ServerPlayerEntity`. Every request requires `operation` (String: `get`, `claim`, or `retract`), `player` (current server player), and `reward` (valid explicitly namespaced identifier String). `claim` also requires `choice` (valid explicitly namespaced identifier String). `get` returns `exists` (Boolean); only when true it also returns `choice` (String) and `retracted` (Boolean). `claim` and `retract` return `changed` (Boolean), reflecting the existing ledger's first-claim and active-claim checks respectively. Invalid requests or identifiers throw `IllegalArgumentException` before mutation. Treat returned maps as immutable snapshots.

Call all operations on the logical server thread, without yielding between eligibility checks and ledger operations; the provider checks the player type, not thread ownership. Never accept unvalidated client choices or requests. Claims and tombstones use the existing component's persistence, respawn copying and owner-only synchronization; this entrypoint neither changes the save format nor delivers rewards. Eligibility, delivery, retraction restrictions and costs, reconciliation and crash safety remain the caller's responsibility as described above. This contract has not been runtime or multiplayer validated.

`CooldownManager` is an instantiable, in-memory, per-player and namespaced-ability utility. Call `tryStart`, `remaining`, `clear`, `clearPlayer` and `clearExpired` on the server thread, supplying the same nondecreasing tick clock for the lifetime of a manager. `tryStart` does not reset an active cooldown; zero duration succeeds without storing one. The owner must periodically call `clearExpired` or clear players to release expired entries, and discard the manager when its server stops. Cooldowns are not saved, synchronized, or automatically shared between manager instances.

### Classpath-independent cooldown interoperability (v1)

Requires separately installed Everbound Core 0.3.0 or later; declare `"everbound_core": ">=0.3.0"` in the consuming mod's `fabric.mod.json`. After initialization, discover `everbound_core:cooldowns_v1` via `FabricLoader.getInstance().getEntrypoints("everbound_core:cooldowns_v1", Function.class)`, require exactly one provider, and cast it as in the track example to `Function<Map<String, Object>, Map<String, Object>>`. No Core imports or reflection are needed.

Every request needs `operation` (String) and `server` (the current `MinecraftServer`). `try_start`, `remaining`, `clear` and `clear_player` additionally require `player` (`java.util.UUID`). The first three also require `ability` (valid explicitly namespaced identifier String). `try_start` and `remaining` require `now` (Long); `try_start` also requires nonnegative `duration` (Long). `clear_expired` needs only `now` (Long) in addition to the common fields. Responses are immutable maps: `try_start` returns `started` (Boolean), `remaining` returns `remaining` (Long), and the three clear operations return an empty map. Unknown operations, invalid identifiers or missing/wrongly typed values throw `IllegalArgumentException`; expiration arithmetic overflow throws `ArithmeticException`.

For example, on the server thread: `cooldowns.apply(Map.of("operation", "try_start", "server", server, "player", playerUuid, "ability", "everbound_combat:sword_dash", "now", tick, "duration", 40L))`. Use `long` values for `tick` and `duration`. Every consumer sharing a server must use the same nondecreasing server-wide tick clock and units, including for `clear_expired`; do not use player age, dimension-local time, or unrelated clocks. Calls must be serialized on that server's logical server thread; the bridge does not enforce this. Validate authorization before accepting any client request, and namespace ability IDs to prevent collisions. `clear_player` and `clear_expired` affect all modules sharing the server manager, so coordinate their use.

The bridge delegates to one Core-owned `CooldownManager` per server, shared by all entrypoint consumers, and discards it when that server stops. Separate directly constructed managers are independent. An active cooldown cannot be restarted; a zero duration succeeds without storing an expiration, and an expiry at or before `now` is inactive. Lookup cleans up the requested expired entry; callers may coordinate `clear_expired` to clean up others. Cooldowns survive player reconnects while the same server runs but are not persisted or synced and are lost on server stop/restart, including an integrated server closing. This bridge has not been runtime or multiplayer validated.

## Milestone boundaries

Beyond the basic Survivor tree, this milestone does not implement Everbound Combat or weapon gameplay, mastery rewards, the nine companion mods, character classes, a general attributes system, active abilities, additional skill trees, economy, quests, a HUD, an administration interface, an XP curve or automatic progression rewards. Adventure's Forgotten Depths, Hollow King participant tracking, rewards and four choices are not implemented here. Combat reportedly compiles using the track entrypoint; direct linked Core API classpath resolution remains unresolved. In-game, dedicated-server and multiplayer behavior has not been validated here.