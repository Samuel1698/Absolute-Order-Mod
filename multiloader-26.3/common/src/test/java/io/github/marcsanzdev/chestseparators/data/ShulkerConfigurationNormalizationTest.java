package io.github.marcsanzdev.chestseparators.data;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShulkerConfigurationNormalizationTest {
    private static PortableShulkerLayout layout(int[] values) {
        return PortableShulkerLayout.fromVisual(Map.of(0, values));
    }

    @Test void identicalVisibleCornersNormalizeAcrossDifferentPaintHistories() {
        var a = layout(new int[]{1, 2, 3, 4, 5, 10, 20, 30, 40});
        var b = layout(new int[]{1, 2, 3, 4, 5, 20, 10, 40, 30});
        assertEquals(a.normalized(), b.normalized());
        assertEquals(a.normalized(), a.normalized().normalized());
        assertNotEquals(a.normalized(), layout(new int[]{1, 2, 3, 4, 5, 40, 30, 20, 10}).normalized());
    }

    @Test void erasedEdgesAndSameColorCornersDoNotPreserveIrrelevantHistory() {
        var a = layout(new int[]{1, 0, 1, 0, 5, 15, 20, 10, 11});
        var b = layout(new int[]{1, 0, 1, 0, 5, 10, 17, 15, 91});
        assertEquals(a.normalized(), b.normalized());
    }

    @Test void groupsNormalizeButGroupBoundariesAndRuleOrderRemain() {
        var a = SlotWhitelist.fromRules(UUID.randomUUID(), List.of(ItemMatchRule.customName("XX"),
                ItemMatchRule.itemType("minecraft:stone")), true, false, true, 3);
        var b = a.withGroupId(UUID.randomUUID());
        var c = a.withGroupId(UUID.randomUUID());
        var d = a.withGroupId(UUID.randomUUID());
        var first = ShulkerFilterNormalization.normalize(Map.of(0, a, 1, a, 53, b));
        var second = ShulkerFilterNormalization.normalize(Map.of(0, c, 1, c, 53, d));
        assertEquals(first, second);
        assertEquals(first, ShulkerFilterNormalization.normalize(first));
        assertEquals(first.get(0).groupId(), first.get(1).groupId());
        assertNotEquals(first.get(0).groupId(), first.get(53).groupId());
        assertNotEquals(first, ShulkerFilterNormalization.normalize(Map.of(0, c, 1, d, 53, d)));
        assertEquals(a.matchingRules(), first.get(0).matchingRules());
        assertEquals(3, first.get(0).targetCount());
        assertFalse(first.get(0).allowShift());
    }

    @Test void placementCreatesIndependentGroupsAndMaps() {
        var rule = new SlotWhitelist(UUID.randomUUID(), List.of("minecraft:stone"), true, true, true, 0);
        var component = ShulkerFilterNormalization.normalize(Map.of(0, rule, 1, rule));
        var a = ShulkerFilterNormalization.freshForPlacement(component);
        var b = ShulkerFilterNormalization.freshForPlacement(component);
        assertNotEquals(a.get(0).groupId(), b.get(0).groupId());
        assertEquals(a.get(0).groupId(), a.get(1).groupId());
        assertEquals(component, ShulkerFilterNormalization.normalize(a));
        assertEquals(component, ShulkerFilterNormalization.normalize(b));
        a.clear();
        assertEquals(2, b.size());
        assertEquals(2, component.size());
    }
}
