package io.github.marcsanzdev.chestseparators.data;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Canonical item-only group labels: group identity is local to a single container. */
public final class ShulkerFilterNormalization {
    private ShulkerFilterNormalization() {}

    public static Map<Integer, SlotWhitelist> normalize(Map<Integer, SlotWhitelist> filters) {
        Map<UUID, UUID> labels = new HashMap<>();
        Map<Integer, SlotWhitelist> result = new HashMap<>();
        new TreeMap<>(filters).forEach((slot, rule) -> {
            UUID id = labels.computeIfAbsent(rule.groupId(), ignored -> UUID.nameUUIDFromBytes(
                    ("absolute-order:shulker-group:" + slot).getBytes(StandardCharsets.UTF_8)));
            result.put(slot, rule.withGroupId(id));
        });
        return Map.copyOf(result);
    }

    /** Independent live group identities for every placed box; no shared mutable map. */
    public static Map<Integer, SlotWhitelist> freshForPlacement(Map<Integer, SlotWhitelist> filters) {
        Map<UUID, UUID> labels = new HashMap<>();
        Map<Integer, SlotWhitelist> result = new HashMap<>();
        filters.forEach((slot, rule) -> result.put(slot,
                rule.withGroupId(labels.computeIfAbsent(rule.groupId(), ignored -> UUID.randomUUID()))));
        return result;
    }
}
