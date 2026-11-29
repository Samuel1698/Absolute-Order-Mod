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

## Patch 0023 — ordered storage and transport (still not enabled)

- `SlotWhitelist.matchingRules()` now stores immutable, ordered rules. The
  legacy constructor and cached `allowedItems()` view expose type-only entries;
  named entries never become broad type-only predicates. Migrate remaining
  legacy consumers before enabling named filters in the editor.
- `ItemMatchRuleStorage` is the common serializer for persistent Minecraft
  codecs (block entities, minecarts, item components), local NBT (inventory,
  Ender Chest, other containers, presets), and the existing six filter payloads.
  The existing string-list shape is unchanged: plain item IDs are unchanged;
  named entries use the reserved `!ao-rule-v1:` prefix, explicit mode and
  URL-safe Base64 UTF-8 fields. Order, duplicate type IDs, exact case, whitespace,
  and Unicode are preserved. Unknown versions and malformed tagged entries
  are rejected rather than interpreted as generic item IDs.
- History snapshots reuse immutable filters; clipboard pastes remap group IDs
  without losing ordered rules, flags, or target counts. Existing preset paths
  use the same local NBT reader/writer.
- The wire field layout is unchanged, and legacy type-only data stays identical.
  This is not a negotiation mechanism: older clients/servers cannot interpret
  tagged named entries. Do not mix versions or downgrade worlds containing
  named filters; use matching fork builds on both ends. A capability/version
  guard must be considered before enabling named filters for general use.
- The editor still only creates type-only entries, and the existing transfer
  logic still uses the legacy view. Do not create named filters manually or
  deploy this intermediate branch to production. Full Gradle tests, including
  the persistent codecs, packet codec, and clipboard, must run under Java 25.


## Patch 0025 — Import Extracted draft UI

- `extractRulesFromSelection()` resolves the actual selected slots (including
  offset inventory keys), keeps each distinct item type/custom-name pair and
  uses the same custom-name component as the shared matcher. Unnamed items and
  search-result imports remain type-only.
- A modal prompts once per distinct named candidate; all three modes are
  offered even when a generic filter for that type is already present. Cancel
  or Escape discards the entire pending import; nothing is added until all
  choices are complete. The left list uses the ordered serialized rule keys,
  and can search by name, remove or reorder distinct named entries. Name-only
  rows use a name-tag icon. Existing hover and preset detail renderers can now
  display serialized entries too. New UI strings use English localization
  fallback; existing strings are untouched.
- This is a **draft-only development milestone**. `canSaveCurrentGroup()`
  intentionally refuses to save named entries, including Save and Exit. A
  named draft can be inspected, reordered or removed, but must not be synced
  to the live inventory until all server and client transfer checks have been
  migrated. Remove this guard only after all enforcement paths and protocol
  compatibility are implemented. Ordinary type-only filters still save.
- Import hover shows detected candidates (named type + name identity before
  the user chooses a mode), not a prediction of final rule choices. The
  existing item-type grid remains a type-only picker.
- Automated tests cover import order, modes, duplicates, coexistence with
  generic entries, cancellation and reserved entry recognition. Minecraft
  Java 25 compile and UI testing must still be run by the user. Do not deploy
  this intermediate build to production.

## Patch 0026 — name-aware inventory routing and retention

- `ItemStackFilterMatcher` resolves a stack to its single most specific rule;
  all shared slot validation, shift-click, pickup empty-slot selection, armor,
  offhand and hotbar swap fallback checks now use actual stacks.
- `InventorySlotRefill` processes type + name, name-only, then type-only
  matches. Within each specificity, partial homes precede empty homes and
  existing slot/list order remains stable. It only draws from unfiltered main
  inventory slots. It still requires vanilla component equality for merging.
  Previously filled generic filtered slots are not drained to refill a named
  slot; priority applies to eligible placement/refill sources.
- `InventoryProtection` retains quantities independently for the winning rule
  in the group, including cross-type name-only matches. `Keep: All` still
  protects matching filtered stacks. No slider or quantity save changes.
- `FilterPriority` has a stack-aware overload with specificity before existing
  group order; shared shift-click and hopper preference helpers use it. The
  old String overload remains solely for the not-yet-migrated hotkey paths.
- Draft save protection remains active. `ModNetworking`, the actual open-
  container Push/Pull and sorting/preview paths in `ChestSeparatorsEditor`,
  and the hopper eligibility check still require migration. Some vanilla
  merging paths (e.g. ground pickup into an existing stack) may precede empty
  slot selection; test the real routing after the remaining migration.
  Do not create named rules manually or deploy this intermediate build.
- Validation: 35 assertions in an isolated Java 21 harness compiling the real
  matcher, refill, protection, transfer policy and priority helpers against
  lightweight Minecraft/whitelist stand-ins passed. This is not a full
  Minecraft API compile, mixin application test, or gameplay test. Run the
  usual Java 25 Gradle tests/build and regression-test ordinary filters.

## Patch 0027 — container routing, previews, and save enablement

- Removes the editor's temporary draft-only save restriction, including Save
  and Exit, and replaces its obsolete preview-only label. Server and client
  invalid-item checks now match the actual stack and its custom name.
- `FilteredTransfer` plans server-side Auto Deposit and Pull and the client's
  Pull preview against copied stack lists. It prefers type + name, name only,
  then type only within each candidate inventory. Within the same specificity
  it merges component-identical stacks first, then fills empty homes in rule
  order. Auto Deposit still visits nearby containers nearest-first. Positive
  Pull targets are counted per winning rule per group, not per registry ID.
- Shift-Pull explicitly bypasses quantity limits and spills into unreserved
  main/hotbar slots (including inactive filters), not active nonmatching
  filters. This replaces vanilla `Inventory.add`, whose filter-aware context
  is now restricted to pickups. Pull no longer targets hidden armor/offhand
  slots. The server and preview use the same planner. Normal manual equipment
  filters are unchanged. Check this intentional routing change in regression
  tests, including when no filters are present.
- Open-container Push still uses vanilla menu clicks. Actual refill replays
  the same source/target plan as the snapshot preview; both deposit passes
  honor specificity, identical stack components, and slot capacity. Container
  group packing, the client prediction and the final previews use the same
  winning rule's rank. Hopper insertion and invalid-item expulsion are also
  name-aware. No gameplay call sites use the type-only `allowedItems()` view.
- Still a development build with version `2.1.0-fork.1`. Use identical patched
  client and server JARs in the isolated test environment. Older builds cannot
  interpret encoded named rules; no protocol negotiation or downgrade support
  has been added. Back up test configurations before writing named entries.
  Exact plain-text custom-name comparison is intended for literal anvil names;
  locale-dependent translated components have not been verified.
- Isolated Java 21 test harness (real matcher, transfer planner, rule priority,
  refill and protection helpers with lightweight Minecraft/whitelist stubs):
  42 assertions passed. Java 25 Gradle build, mixin runtime application and
  real gameplay have not been verified for 0027. User reported 0026 tests pass.

### Required manual checks before tagging 2.2.0-fork.1

1. Import the same color shulker boxes named XX and YY using all three modes;
   save, reopen, restart, copy/paste, undo/redo, and apply named/empty presets.
2. Test explicit named homes overlapping generic filters: pickup, refill,
   main-inventory and hotbar Shift-click, number-key displacement, manual
   placement, full named homes and fallback. No unwanted hotbar drain.
3. Normal Pull with Keep: 1/16/All, distinct named rules of the same item
   type, and name-only rules across different item types. Compare preview with
   actual transfer. Shift-Pull must bypass caps but preserve active filters.
4. Push and Auto Deposit: named vs unnamed, same name/different item type,
   wrong name/case, full slots, retained quantities and preview consistency.
   Different shulker contents must never merge just because names match.
5. Hopper insertion, expulsion warning and actual behavior, 27/54-slot Ender
   Chest (including lower half), normal and double chests, and shulker filters.
6. Repeat with matching client/server builds on the standalone WSL 26.3
   server; relog and restart it, and verify a second player's private filters
   and shared containers. Verify legacy type-only filters and empty presets.

## Patch 0028 — release preparation

- User reported patch 0027 working. Earlier patches passed the reported build
  and tests; individual multiplayer/expanded-container scenarios are not
  separately recorded for this release. Keep the checklist above for final
  validation.
- Bump only the 26.3 module to `2.2.0-fork.1`. Package the original MIT license
  in the Fabric JAR and update release documentation. No gameplay, matching,
  serialization, dependencies, or network code changes.
- Use matching client/server versions; the tagged rule encoding is not
  understood by older versions. No mixed-version guard is added here.
- Build and test the final artifact with Java 25 before tagging.
