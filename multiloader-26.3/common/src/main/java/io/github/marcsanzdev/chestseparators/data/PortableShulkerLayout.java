package io.github.marcsanzdev.chestseparators.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Immutable visual data, suitable for native item component equality. No UUID or mutable file reference. */
public record PortableShulkerLayout(Map<Integer, List<Integer>> slots) {
    // A serialization safety bound, not a shulker capacity. Actual menu bounds belong to the editor.
    public static final int MAX_SLOT_INDEX = 4095;
    public static final int CHANNELS = 9;
    public static final PortableShulkerLayout EMPTY = new PortableShulkerLayout(Map.of());

    public PortableShulkerLayout {
        Map<Integer, List<Integer>> copy = new HashMap<>();
        for (var entry : slots.entrySet()) {
            int index = entry.getKey();
            if (index < 0 || index > MAX_SLOT_INDEX) throw new IllegalArgumentException("Invalid layout slot");
            List<Integer> values = List.copyOf(entry.getValue());
            if (values.size() != CHANNELS) throw new IllegalArgumentException("Invalid layout channel count");
            // Ignore slots with no visual decoration. Preserve all painted-edge order for now.
            if (values.subList(0, 5).stream().anyMatch(value -> value != 0)) copy.put(index, values);
        }
        slots = Map.copyOf(copy);
    }

    public boolean isEmpty() {
        return slots.isEmpty();
    }

    public static PortableShulkerLayout fromVisual(Map<Integer, int[]> source) {
        Map<Integer, List<Integer>> values = new HashMap<>();
        source.forEach((slot, channels) -> values.put(slot, java.util.Arrays.stream(channels).boxed().toList()));
        return new PortableShulkerLayout(values);
    }

    /** Each editor gets its own mutable arrays; changing one never modifies a stored component. */
    public Map<Integer, int[]> toVisual() {
        Map<Integer, int[]> copy = new HashMap<>();
        slots.forEach((slot, values) -> copy.put(slot, values.stream().mapToInt(Integer::intValue).toArray()));
        return copy;
    }

}
