package io.github.marcsanzdev.chestseparators.data;

import java.util.UUID;

/** Pure migration guard. Never overwrite conflicting portable data or strip an unrelated UUID. */
public final class LegacyShulkerMigration {
    private LegacyShulkerMigration() {}

    public static boolean canMigrate(UUID current, UUID expected, PortableShulkerLayout existing,
            PortableShulkerLayout requested, int slotCount, boolean otherViewer) {
        return current != null && current.equals(expected) && !otherViewer && slotCount > 0
                && requested.slots().keySet().stream().allMatch(i -> i < slotCount)
                && (existing.isEmpty() || existing.normalized().equals(requested.normalized()));
    }
}
