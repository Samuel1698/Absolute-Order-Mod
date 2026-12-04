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
        assertTrue(LegacyShulkerMigration.canMigrate(legacy, legacy, empty, empty, 27, false));
        assertTrue(LegacyShulkerMigration.canMigrate(legacy, legacy, empty, at(0, -1), 27, false));
    }
    @Test void rejectsStaleAndAbsentIdentities() {
        assertFalse(LegacyShulkerMigration.canMigrate(legacy, UUID.randomUUID(), empty, empty, 27, false));
        assertFalse(LegacyShulkerMigration.canMigrate(null, legacy, empty, empty, 27, false));
    }
    @Test void respectsActualCapacityAndOtherViewers() {
        assertFalse(LegacyShulkerMigration.canMigrate(legacy, legacy, empty, at(53, -1), 27, false));
        assertTrue(LegacyShulkerMigration.canMigrate(legacy, legacy, empty, at(53, -1), 54, false));
        assertFalse(LegacyShulkerMigration.canMigrate(legacy, legacy, empty, empty, 27, true));
    }
    @Test void refusesConflictingPortableDataButAllowsEquivalentData() {
        assertFalse(LegacyShulkerMigration.canMigrate(legacy, legacy, at(0, -1), empty, 27, false));
        assertFalse(LegacyShulkerMigration.canMigrate(legacy, legacy, at(0, -1), at(0, -2), 27, false));
        assertTrue(LegacyShulkerMigration.canMigrate(legacy, legacy, at(0, -1), at(0, -1).normalized(), 27, false));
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
