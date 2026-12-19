# Changelog

## Unreleased

- Reject invalid track identifiers with the documented `IllegalArgumentException`; ignore missing or empty saved track and reward identifiers instead of interpreting them as `minecraft:`. Existing valid data and entrypoints are unchanged.
- Reviewed CCA's always-copy registration and owner-only synchronization; in-game and multiplayer validation remain pending.

## 0.5.1

- Added the read-only `everbound_core:progression_snapshot_v1` Fabric entrypoint and `everbound_core_progression_snapshot_v1` Loader capability for classpath-independent server-side progression snapshots. Existing APIs and saves are unchanged; runtime and multiplayer validation remain pending.

## 0.5.0

- Expanded the Survivor tree with Miner, Spelunker and Forager gathering effects, and up to three additional points from mature crop harvests in survival mode.
- Redesigned the scrollable tree screen with custom emblem art, branch prerequisites and both point sources. Existing unlocks and shared APIs remain unchanged.
- Runtime, dedicated-server and multiplayer validation remain pending; farmable point sources and skill reset remain limitations.

## 0.4.0

- Added the Survivor skill tree and K-key owo-ui screen, using existing per-player tracks and credited kills. Vitality, Momentum and Sustenance unlock server-side and apply effects on credited kills.
- Added owo-lib as a required bundled dependency. Existing progression, reward and cooldown interoperability APIs remain available. Runtime and multiplayer validation remain pending.

## 0.3.0

- Added a classpath-independent, server-scoped cooldown entrypoint backed by `CooldownManager`. Runtime and multiplayer integration remain untested; cooldowns remain transient.

## 0.2.0

- Added a versioned classpath-independent reward ledger entrypoint backed by existing player claims. Runtime and multiplayer integration remain untested.
- Added a versioned Fabric entrypoint for classpath-independent server-side access to existing progression tracks; runtime integration remains untested.
- Added a persistent, owner-synchronized individual reward claim ledger with one choice per reward and permanent optional retraction. Fulfillment, costs and crash-safe transactions remain the caller's responsibility.
- Forgotten Depths and Hollow King rewards are not implemented; direct linked Core API references remain blocked by a compilation classpath issue, while Combat reportedly compiles using track interoperability.
- Added independent namespaced level 0–50 progression tracks with per-level progress to the existing player component, retaining existing saved fields and owner-only sync.
- Weapon categories, mastery advancement rules and combat gameplay are not implemented yet.

## 0.1.0

- Established the Fabric 1.21.11 Core metadata and public API.
- Added saved, owner-synchronized player progression with death and credited-kill statistics.
- Added a reusable transient cooldown manager.