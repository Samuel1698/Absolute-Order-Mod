package io.github.marcsanzdev.chestseparators.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Shared persistence format for the item component and the placed block entity. */
public final class PortableShulkerLayoutCodec {
    private PortableShulkerLayoutCodec() {}

    // String keys work with both NBT and JSON, as in SlotWhitelist.MAP_CODEC.
    public static final Codec<PortableShulkerLayout> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT.listOf())
            .comapFlatMap(PortableShulkerLayoutCodec::decode, PortableShulkerLayoutCodec::encode);

    private static DataResult<PortableShulkerLayout> decode(Map<String, List<Integer>> source) {
        try {
            Map<Integer, List<Integer>> values = new HashMap<>();
            for (var entry : source.entrySet()) {
                int slot = Integer.parseInt(entry.getKey());
                if (!Integer.toString(slot).equals(entry.getKey())) throw new IllegalArgumentException("Invalid slot key");
                values.put(slot, entry.getValue());
            }
            return DataResult.success(new PortableShulkerLayout(values));
        } catch (IllegalArgumentException ex) {
            return DataResult.error(() -> "Invalid shulker layout: " + ex.getMessage());
        }
    }

    private static Map<String, List<Integer>> encode(PortableShulkerLayout layout) {
        Map<String, List<Integer>> values = new TreeMap<>();
        layout.slots().forEach((slot, channels) -> values.put(Integer.toString(slot), channels));
        return values;
    }
}
