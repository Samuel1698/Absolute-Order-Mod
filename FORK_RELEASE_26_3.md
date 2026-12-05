# Absolute Order community fork — release 2.3.0-fork.1

**Minecraft:** 26.3 / Fabric / Java 25.
**Artifact:** `AbsoluteOrder-2.3.0-fork.1-fabric-mc26.3.jar`.
**Mod ID:** `chestseparators` (unchanged).
**Previous release:** `v2.2.0-fork.1-mc26.3`.
**Feature branch:** `feature/stackable-shulker-compatibility`, patches 0029–0037.

## Changes since 2.2.0-fork.1

- Ordinary shulker boxes no longer gain a persistent UUID when crafted, placed, opened, or broken by updated clients and servers.
- New customized shulkers carry visual layouts in the `chestseparators:shulker_layout` data component and filters in the existing whitelist component. Layouts and filter group IDs are normalized on the applicable save/export paths, permitting identically configured boxes to stack when all other item components agree.
- Placed boxes get independent editing state and filter group identities. Changing one does not change the remaining stack.
- A contextual Upgrade button appears for legacy UUID-bearing shulkers. Explicit confirmation migrates the visible layout, preserves filters and contents, and retains the original client-local layout file and its migration backup. No automatic UUID stripping or migration keyboard shortcuts.
- Hybrid boxes with an existing portable layout and no local layout retain their portable data during migration. Genuinely conflicting nonempty layouts are rejected to avoid discarding either configuration.
- Named filters, retained quantities, inventory routing, previews, and empty presets from previous releases remain supported.

## Stack-size and compatibility

This fork does not increase maximum stack sizes. Use a compatible stackable-shulker datapack or mod if desired. Normal Minecraft stack limits and complete item-component equality still determine merging, including names and contents. Inventory capacity is not hardcoded to 27 or 54 by this change. Expanded shulker compatibility needs the final integration test with the actual expansion mod installed.

Install the same 2.3.0-fork.1 JAR on the server and every client; remove superseded JARs. The new data-component registry entry is absent from older versions, so standard Fabric registry synchronization is expected to reject outdated clients on connection. Mixed-version login has not yet been verified in gameplay. No custom version negotiation is implemented.

Before upgrading, back up the world, server configs, and each relevant client's `config/chestseparators` directory. For a legacy box, open it on the client with the desired saved layout, inspect the layout, click Upgrade, then confirm. This makes that client's layout the shared portable layout; other players' old local layout files remain on disk but are no longer automatically used for that box. The button disappears after successful server acknowledgement. Legacy boxes are otherwise left untouched. Rollback requires restoring pre-upgrade data as well as the old JAR; do not downgrade a world containing portable components without a backup.

## Build and verify

From `multiloader-26.3` with JDK 25:

```bash
./gradlew :common:test :fabric:build --no-daemon
```

Use `fabric/build/libs/AbsoluteOrder-2.3.0-fork.1-fabric-mc26.3.jar`, not the raw or sources JAR. Check `fabric.mod.json` for version and `LICENSE.txt` inside the archive. Preserve upstream copyright and MIT license. Dependencies and mod ID are unchanged.

The user confirmed the singleplayer implementation tests through 0036, including ordinary and customized stacking, explicit migration, and the hybrid-box regression. The 0037 release-only build has not yet been run. The assistant has not independently compiled the full Minecraft project or performed gameplay tests. Before deployment, test matching clients on a standalone 26.3 Fabric server with the stack-size datapack and actual 54-slot shulker expansion mod; check high slots, counts, independent edits, migration, reconnect/restart, and two-player visibility. Already-open editors do not receive a broadcast of visual edits; reopen to refresh. Test an old 2.2.0 client separately for the expected registry mismatch. See `multiloader-26.3/SHULKER_STACKING_NOTES.md` for historical implementation details. Architectury development launch may fail on LWJGL Java 27 multi-release classes; use the standalone Fabric server for integration testing.

After verification, merge the feature branch into the fork's main, rebuild, and tag `v2.3.0-fork.1-mc26.3`. Publish the distributable and SHA-256 checksum from the tagged revision. Leave `contrib/inventory-filters-and-fabric-26.3` unchanged so the existing upstream PR remains independent.
