package io.github.marcsanzdev.chestseparators.data;

import java.util.UUID;

/** A temporary editor key is never exported to item components or world saves. */
public final class ShulkerIdentity {
    private UUID persistent;
    private UUID editorKey;

    public UUID persistent() {
        return persistent;
    }

    public UUID editorKey() {
        if (persistent != null) return persistent;
        if (editorKey == null) editorKey = UUID.randomUUID();
        return editorKey;
    }

    /** Only the key issued by this instance may be promoted; never trust arbitrary client UUIDs. */
    public boolean promote(UUID expected) {
        if (expected == null || persistent != null || !expected.equals(editorKey)) return false;
        persistent = editorKey;
        return true;
    }

    public void restore(UUID value) {
        persistent = value;
        editorKey = null;
    }
}
