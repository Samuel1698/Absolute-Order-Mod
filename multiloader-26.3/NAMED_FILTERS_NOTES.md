# Named item filters — development notes

Baseline: released `2.1.0-fork.1` / patches 0001–0021, user-confirmed local
commit `43774c905f15e0818b9f4aab89d78f895f0aaaf7`. Source snapshot used for
patch generation: `AbsoluteOrder-fork-source-mc26.3-v6.zip`.

## Patch 0022 — matching foundation (not yet an enabled feature)

- Introduces `ItemMatchRule` with three modes: item type, item type + custom
  name, and custom name only. Names compare exact plain text, including case
  and whitespace, not text styling or the localized default item name.
- `ItemStackFilterMatcher` reads `DataComponents.CUSTOM_NAME` and the item
  registry ID. It does not read shulker contents, stack count, enchantments,
  or other components. Vanilla component equality must still guard real stack
  merges; matching a filter does not imply stacks can combine.
- Specificity: type + name > name only > type only. Equal specificity retains
  list order. `bestMatchIndex` identifies one winning rule for overlapping
  entries. This is a building block for future routing and per-entry retention.
- `SlotWhitelist.matchingRules()` exposes existing IDs as ordered type-only
  rules. Existing constructors, codecs, stored formats, networking, gameplay,
  UI, and mod version are deliberately unchanged in this first patch.
- Plain-text comparison is designed for ordinary anvil-assigned literal names.
  Locale-dependent/translatable custom-name components require additional
  client/server consistency checks before enabling the feature.

## Remaining work before release

1. Add persistent ordered rule entries, backward-compatible migration, packet
   handling, protocol compatibility, copies/presets/history.
2. Preserve the actual extracted item identity in Import Extracted, offer the
   three approved modes for named items, and support rendering/reordering
   entries without collapsing distinct named items of the same type.
3. Move all routing, retention, transfer/preview, container and hopper checks
   onto the same rule matching system; apply specificity across groups, retain
   normal capacity and stack-component checks, and preserve hotbar behavior.
4. Regression test persistence, multiplayer, expanded Ender Chests, overlapping
   rules and quantities; bump the version to `2.2.0-fork.1` only for the release.

Build from `multiloader-26.3` with Java 25:
`./gradlew :common:test :fabric:build --no-daemon`.
