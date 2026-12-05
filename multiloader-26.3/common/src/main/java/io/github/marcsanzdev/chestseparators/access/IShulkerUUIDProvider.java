package io.github.marcsanzdev.chestseparators.access;

import java.util.UUID;
import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayout;

// Duck interface to expose the internal UUID of a Shulker Box.
// This allows other parts of the codebase to retrieve or modify the unique identifier
// without needing direct access to the modified BlockEntity class.
public interface IShulkerUUIDProvider {

    // Pure read of the persistent UUID. Ordinary boxes return null, including during drops.
    UUID getShulkerUUID();

    // Server-only temporary key used by the editor; not exported until promoted.
    UUID getShulkerEditorKey();

    // Promote only a key issued by this block entity, after a customization is saved.
    void persistShulkerEditorKey(UUID expected);

    // Restores a previously saved UUID into this Shulker Box instance.
    // Used when the block is placed back into the world from an ItemStack.
    void setShulkerUUID(UUID uuid);

    // Portable visual data is separate from legacy UUID identity, and immutable.
    PortableShulkerLayout getShulkerLayout();

    void setShulkerLayout(PortableShulkerLayout layout);
}
