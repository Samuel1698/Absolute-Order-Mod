package io.github.marcsanzdev.chestseparators.data;

import java.util.Optional;
import java.util.UUID;

/** Resolve a migration without discarding either of two conflicting nonempty layouts. */
public final class LegacyShulkerMigration {
    private LegacyShulkerMigration() {}

    public static Optional<PortableShulkerLayout> resolveLayout(UUID current, UUID expected,
            PortableShulkerLayout existing, PortableShulkerLayout requested, int slotCount, boolean otherViewer) {
        if (current == null || !current.equals(expected) || otherViewer || slotCount <= 0) {
            return Optional.empty();
        }
        // Hybrid boxes may already contain portable data even though they still have a UUID.
        // An empty local layout must not erase that data. If both are nonempty, require equivalence.
        var stored = existing.normalized();
        var local = requested.normalized();
        if (!stored.isEmpty() && !local.isEmpty() && !stored.equals(local)) {
            return Optional.empty();
        }
        var result = stored.isEmpty() ? local : stored;
        if (result.slots().keySet().stream().anyMatch(i -> i >= slotCount)) {
            return Optional.empty();
        }
        return Optional.of(result);
    }
}
