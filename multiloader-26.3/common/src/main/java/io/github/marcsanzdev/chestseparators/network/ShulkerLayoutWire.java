package io.github.marcsanzdev.chestseparators.network;

import io.github.marcsanzdev.chestseparators.data.PortableShulkerLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** Bounded wire representation, independent of the persistent codec. */
final class ShulkerLayoutWire {
    private ShulkerLayoutWire() {}

    static PortableShulkerLayout read(RegistryFriendlyByteBuf buf) {
        int size = buf.readInt();
        if (size < 0 || size > PortableShulkerLayout.MAX_SLOT_INDEX + 1) {
            throw new IllegalArgumentException("Invalid shulker layout size");
        }
        Map<Integer, List<Integer>> slots = new HashMap<>();
        for (int i = 0; i < size; i++) {
            int slot = buf.readInt();
            List<Integer> channels = new ArrayList<>(PortableShulkerLayout.CHANNELS);
            for (int c = 0; c < PortableShulkerLayout.CHANNELS; c++) channels.add(buf.readInt());
            if (slots.put(slot, channels) != null) throw new IllegalArgumentException("Duplicate layout slot");
        }
        return new PortableShulkerLayout(slots);
    }

    static void write(RegistryFriendlyByteBuf buf, PortableShulkerLayout layout) {
        buf.writeInt(layout.slots().size());
        layout.slots().forEach((slot, channels) -> {
            buf.writeInt(slot);
            channels.forEach(value -> buf.writeInt(value));
        });
    }
}
