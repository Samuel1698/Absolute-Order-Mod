# Absolute Order community fork — release 2.2.0-fork.1

**Minecraft:** 26.3 / Fabric / Java 25.
**Artifact:** `AbsoluteOrder-2.2.0-fork.1-fabric-mc26.3.jar`.
**Mod ID:** `chestseparators` (unchanged).
**Previous release:** `v2.1.0-fork.1-mc26.3` (commit `43774c905f15e0818b9f4aab89d78f895f0aaaf7`).
**Feature branch:** `feature/named-item-filters`, patches 0022–0028.

## Changes since 2.1.0-fork.1

- Import Extracted offers item type only, item type + custom name, and custom name only for named items. Unnamed imports retain their previous behavior.
- Exact custom-name matching, including capitalization and spaces. Shulker contents and text styling do not affect filter matching; normal stack compatibility still applies.
- Named rules are stored and synchronized with existing filters, presets and clipboard/history operations. More specific named rules take priority during eligible routing and retained quantities apply per winning rule within each group.
- Name-aware pickup, refill, manual/Shift-click/hotbar routing, Auto Deposit, Push/Pull and previews, hopper and container handling, including size-aware Ender Chest handling.
- Intentionally empty inventory/container presets can be saved, named, reapplied and deleted.
- Shift-Pull bypasses quantity caps but respects active nonmatching filters; Pull no longer targets hidden equipment slots.
- Existing type-only entries retain their original stored representation. Prior inventory protection and slider features remain.

## Build and verify

From `multiloader-26.3` with JDK 25:

```bash
./gradlew :common:test :fabric:build --no-daemon
```

Use the non-raw, non-sources JAR in `fabric/build/libs/`. Check `fabric.mod.json` for the release version and `LICENSE.txt` inside the JAR. Preserve upstream copyright and MIT license. Dependency versions and mod ID are unchanged.

## Upgrade and compatibility

Install the same 2.2.0-fork.1 build on the server and every modded client. Remove superseded Absolute Order JARs from the active mods folders. Back up the world, server mod/config files and client filter/preset data before upgrading. Old releases cannot interpret the encoded named rules; do not mix versions or downgrade data containing named rules. There is no automatic protocol negotiation or version enforcement in this release. For rollback restore pre-upgrade saved data as well as the old JAR. Literal anvil names are the supported matching case; translated custom-name components have not been verified.

The user reported the 0027 implementation working and earlier build/tests passing. The final 0028 version/packaging change requires a fresh Java 25 build; the assistant has not independently compiled or run Minecraft. Confirm the full dedicated-server test checklist in `multiloader-26.3/NAMED_FILTERS_NOTES.md`, including expanded Ender Chests and persistence, before production deployment. Architectury development launch may fail on LWJGL's Java 27 multi-release classes; use the standalone Fabric server instead. Other Minecraft modules and loaders are unchanged.

After verification, merge `feature/named-item-filters` into the fork's main and tag `v2.2.0-fork.1-mc26.3`. Publish the JAR and SHA-256 checksum from the tagged revision. Leave `contrib/inventory-filters-and-fabric-26.3` unchanged so the existing upstream PR remains independent.
