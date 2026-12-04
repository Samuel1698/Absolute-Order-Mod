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

    /** Canonicalize only paint-order differences that do not affect rendered corners.
     * The renderer compares horizontal and vertical edges within the same slot; ties favor horizontal.
     * Retain the winner of each differently colored, occupied corner, not the global paint history.
     */
    public PortableShulkerLayout normalized() {
        Map<Integer, int[]> visual = toVisual();
        for (int[] c : visual.values()) {
            int[] ranks = new int[4];
            // The constraints form a DAG (the original sequence, with horizontal winning ties).
            // Four relaxation passes suffice for four edges. Same-color corners need no constraint.
            for (int pass = 0; pass < 4; pass++) {
                for (int h = 0; h < 2; h++) {
                    for (int v = 2; v < 4; v++) {
                        if (c[h] == 0 || c[v] == 0 || c[h] == c[v]) continue;
                        int winner = c[5 + h] >= c[5 + v] ? h : v;
                        int loser = winner == h ? v : h;
                        ranks[winner] = Math.max(ranks[winner], ranks[loser] + 1);
                    }
                }
            }
            System.arraycopy(ranks, 0, c, 5, 4);
        }
        return fromVisual(visual);
    }

    /** Each editor gets its own mutable arrays; changing one never modifies a stored component. */
    public Map<Integer, int[]> toVisual() {
        Map<Integer, int[]> copy = new HashMap<>();
        slots.forEach((slot, values) -> copy.put(slot, values.stream().mapToInt(Integer::intValue).toArray()));
        return copy;
    }

}
