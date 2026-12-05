package io.github.marcsanzdev.chestseparators.data;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShulkerIdentityTest {
    @Test void ordinaryReadsAndEditorSessionsDoNotPersistIdentity() {
        var identity = new ShulkerIdentity();
        assertNull(identity.persistent());
        UUID key = identity.editorKey();
        assertNotNull(key);
        assertEquals(key, identity.editorKey());
        assertNull(identity.persistent());
    }

    @Test void onlyIssuedKeyCanBePromoted() {
        var identity = new ShulkerIdentity();
        assertFalse(identity.promote(UUID.randomUUID()));
        UUID key = identity.editorKey();
        assertFalse(identity.promote(null));
        assertFalse(identity.promote(UUID.randomUUID()));
        assertNull(identity.persistent());
        assertTrue(identity.promote(key));
        assertEquals(key, identity.persistent());
        assertFalse(identity.promote(key));
    }

    @Test void restoresLegacyIdentityWithoutReplacingIt() {
        var identity = new ShulkerIdentity();
        UUID existing = UUID.randomUUID();
        identity.restore(existing);
        assertEquals(existing, identity.persistent());
        assertEquals(existing, identity.editorKey());
        assertFalse(identity.promote(UUID.randomUUID()));
        assertEquals(existing, identity.persistent());
    }

    @Test void independentBoxesNeverShareNewEditorKeys() {
        var first = new ShulkerIdentity();
        var second = new ShulkerIdentity();
        assertNotEquals(first.editorKey(), second.editorKey());
        assertTrue(first.promote(first.editorKey()));
        assertNull(second.persistent());
    }

    @Test void loadingOrdinaryBoxInvalidatesOldTemporaryKey() {
        var identity = new ShulkerIdentity();
        UUID key = identity.editorKey();
        identity.restore(null);
        assertFalse(identity.promote(key));
        assertNull(identity.persistent());
    }
}
