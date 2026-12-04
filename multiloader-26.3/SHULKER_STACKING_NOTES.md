# Patch 0029 — Lazy persistent shulker identity

Baseline: Minecraft 26.3 Fabric, Absolute Order fork 2.2.0-fork.1 (patches 0001–0028). No version bump yet. Build using Java 25, `./gradlew :common:test :fabric:build --no-daemon`.

## Scope

- `getShulkerUUID()` is a pure read. Block drop, component collection, creative drop and client interaction callers no longer allocate identity.
- Updated clients receive a menu-scoped temporary editor key on open. The key is not exported to world NBT or item components. When actual container settings are saved, the client requests promotion of that key, and the server checks the currently open menu, backing block entity and server-issued key. This preserves the existing client-local visual file format and server whitelist component format.
- Legacy UUIDs are preserved even if no whitelist exists: an independent client's visual configuration may reference that UUID. The patch does not strip existing item components or repair legacy duplicated identities. A legacy client that only supports the old UUID packet retains on-open allocation to prevent losing its local visuals; use the updated fork on both sides for stacking.
- No max-stack-size, inventory capacity, contents, recipes or item merging code is changed. No deterministic UUID/content-addressed sharing is implemented. Customized boxes remain uniquely identified; do not force them to share UUIDs. To support customized stacking safely, migrate local visual data to immutable item-carried configuration or an immutable content-addressed store, with separate per-instance editing and legacy migration.

## Manual regression tests (disposable world, client and dedicated server updated)

1. Craft and give ordinary empty boxes with the datapack installed. Inspect `/data get entity @s SelectedItem`; confirm maximum stack size remains 64 and `chestseparators:shulker_uuid` is absent. Compare all other components if they still do not stack.
2. Place/break without opening; then repeat after opening/closing without editing. Both should stack with identical ordinary boxes. Repeat after saving only an inventory filter or applying an empty container preset.
3. Place one box from a stack of 64; customize a separator only, break, replace, reopen. The stack remainder must remain uncustomized and the placed box must preserve its UUID and layout. Repeat for filter-only, named-filter, layout+filter, 54-slot contents, server restart and reconnect. Verify total item counts and contents.
4. Verify a legacy customized box retains its UUID and visuals, and a box with unknown legacy UUID is not automatically stripped. Creative break should preserve customized boxes as before; ordinary empty creative boxes follow vanilla behavior.
5. With two players, verify each opened shulker has a distinct temporary key unless it already carries the same legacy UUID; edit one and ensure the other's configuration does not change. Test editing immediately after open and after closing/reopening, including inventory presets.

## Verification

The pure Java identity lifecycle can be checked independently of Minecraft. JUnit tests exercise temporary keys, promotion, legacy restore, independence, and stale key rejection. Full Gradle compilation and gameplay have not been verified in this environment. Do not deploy before testing both sides and backing up world and client-local layouts.

# Patch 0030 — Portable visual layout storage foundation

- New `chestseparators:shulker_layout` component stores the nine visual channels for each decorated slot in an immutable value object. The same codec stores the layout on placed shulker block entities. Empty layouts are omitted on export. The component follows normal placement, drop and creative preservation paths; duplicated NBT is removed when the item is created from the block.
- No change to max stack size, item contents, filter group IDs, legacy UUIDs, or client-local editing. The existing editor **does not read or write the portable component yet**. This is a storage checkpoint, not the completed portable-layout feature. Do not edit a command-generated portable test box until the editor migration is implemented.
- Layout values compare by content, not identity. The model takes defensive copies; mutable editor arrays are independent. Paint sequence normalization is intentionally deferred because relative paint order affects rendering. The serialization safety bound of 4096 slots is not an inventory capacity setting. Actual valid slot indices must be checked when the editor/network integration is added.
- New component registration requires updated clients and servers. No automatic migration or removal of legacy UUIDs is attempted. Legacy local visual files may differ across players and must be preserved before any migration.
- Manual storage test (disposable world, Survival to verify normal drops): `/give @s minecraft:shulker_box[minecraft:max_stack_size=64,chestseparators:shulker_layout={"0":[-65536,0,0,0,0,1,0,0,0]}] 2`. Place one box, save/reopen world, break it, inspect `SelectedItem`, and compare with the remaining box. Repeat with a different color value; the components should no longer compare equal. The component is not rendered by the editor in 0030. Use the datapack as before, and check other vanilla components if merging still fails.
- Run the previous lazy UUID regressions as well. The 54-slot scenario can be deferred to multiplayer integration; the data model tests exercise index 53 without assuming a physical inventory capacity.
- Build and runtime remain unverified until the Java 25 Gradle build and gameplay checks run on the user's machine.
