package io.github.marcsanzdev.chestseparators.data;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LegacyShulkerMigrationTest {
    private final UUID legacy = UUID.randomUUID();
    private final PortableShulkerLayout empty = PortableShulkerLayout.EMPTY;
    private PortableShulkerLayout at(int slot, int color) {
        return new PortableShulkerLayout(Map.of(slot, List.of(color,0,0,0,0,1,0,0,0)));
    }
    @Test void permitsConfirmedEmptyAndDecoratedLegacyBoxes() {
        assertTrue(LegacyShulkerMigration.resolveLayout(legacy, legacy, empty, empty, 27, false).isPresent());
        assertTrue(LegacyShulkerMigration.resolveLayout(legacy, legacy, empty, at(0, -1), 27, false).isPresent());
    }
    @Test void rejectsStaleAndAbsentIdentities() {
        assertFalse(LegacyShulkerMigration.resolveLayout(legacy, UUID.randomUUID(), empty, empty, 27, false).isPresent());
        assertFalse(LegacyShulkerMigration.resolveLayout(null, legacy, empty, empty, 27, false).isPresent());
    }
    @Test void respectsActualCapacityAndOtherViewers() {
        assertFalse(LegacyShulkerMigration.resolveLayout(legacy, legacy, empty, at(53, -1), 27, false).isPresent());
        assertTrue(LegacyShulkerMigration.resolveLayout(legacy, legacy, empty, at(53, -1), 54, false).isPresent());
        assertFalse(LegacyShulkerMigration.resolveLayout(legacy, legacy, empty, empty, 27, true).isPresent());
    }
    @Test void refusesConflictingPortableDataButAllowsEquivalentData() {
        assertEquals(at(0, -1).normalized(), LegacyShulkerMigration.resolveLayout(legacy, legacy, at(0, -1), empty, 27, false).orElseThrow());
        assertFalse(LegacyShulkerMigration.resolveLayout(legacy, legacy, at(0, -1), at(0, -2), 27, false).isPresent());
        assertTrue(LegacyShulkerMigration.resolveLayout(legacy, legacy, at(0, -1), at(0, -1).normalized(), 27, false).isPresent());
    }
    @Test void hybridBoxPreservesExistingPortableLayoutAndChecksItsCapacity() {
        var fromScreenshot = at(0, -65536);
        assertEquals(fromScreenshot.normalized(), LegacyShulkerMigration.resolveLayout(
                legacy, legacy, fromScreenshot, empty, 27, false).orElseThrow());
        assertEquals(empty, LegacyShulkerMigration.resolveLayout(
                legacy, legacy, empty, empty, 27, false).orElseThrow());
        assertEquals(at(0, -2).normalized(), LegacyShulkerMigration.resolveLayout(
                legacy, legacy, empty, at(0, -2), 27, false).orElseThrow());
        assertTrue(LegacyShulkerMigration.resolveLayout(
                legacy, legacy, at(53, -1), empty, 27, false).isEmpty());
        assertEquals(at(53, -1).normalized(), LegacyShulkerMigration.resolveLayout(
                legacy, legacy, at(53, -1), empty, 54, false).orElseThrow());
        assertTrue(LegacyShulkerMigration.resolveLayout(
                legacy, legacy, fromScreenshot, empty, 27, true).isEmpty());
        assertTrue(LegacyShulkerMigration.resolveLayout(
                legacy, UUID.randomUUID(), fromScreenshot, empty, 27, false).isEmpty());
    }
    @Test void migratedIdentityCannotBeReusedByAnOldPacket() {
        var identity = new ShulkerIdentity();
        identity.restore(legacy);
        identity.restore(null);
        assertNull(identity.persistent());
        assertFalse(identity.promote(legacy));
        assertNotEquals(legacy, identity.editorKey());
    }
}
