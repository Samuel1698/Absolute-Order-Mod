package io.github.marcsanzdev.chestseparators.data;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class ItemMatchRuleTest {
    private static final String PURPLE = "minecraft:purple_shulker_box";
    private static final String BLUE = "minecraft:blue_shulker_box";
    private static final String NAME = "Building Materials";

    @Test void itemTypeMatchesBothNamedAndUnnamedItems() {
        var rule = ItemMatchRule.itemType(PURPLE);
        assertTrue(rule.matches(PURPLE, null));
        assertTrue(rule.matches(PURPLE, NAME));
        assertFalse(rule.matches(BLUE, NAME));
    }

    @Test void typeAndNameRequiresBothExactly() {
        var rule = ItemMatchRule.itemTypeAndName(PURPLE, NAME);
        assertTrue(rule.matches(PURPLE, NAME));
        assertFalse(rule.matches(PURPLE, null));
        assertFalse(rule.matches(PURPLE, "building Materials"));
        assertFalse(rule.matches(PURPLE, NAME + " "));
        assertFalse(rule.matches(BLUE, NAME));
    }

    @Test void nameOnlyWorksAcrossItemTypesButNotUnnamedItems() {
        var rule = ItemMatchRule.customName(NAME);
        assertTrue(rule.matches(PURPLE, NAME));
        assertTrue(rule.matches(BLUE, NAME));
        assertTrue(rule.matches("minecraft:diamond_pickaxe", NAME));
        assertFalse(rule.matches(PURPLE, null));
        assertFalse(rule.matches(PURPLE, "Redstone"));
        assertFalse(rule.matches(null, NAME));
    }

    @Test void specificityWinsOverGenericListOrder() {
        var rules = List.of(ItemMatchRule.itemType(PURPLE), ItemMatchRule.customName(NAME),
                ItemMatchRule.itemTypeAndName(PURPLE, NAME));
        assertEquals(2, ItemMatchRule.bestMatchIndex(rules, PURPLE, NAME));
        assertEquals(1, ItemMatchRule.bestMatchIndex(rules, BLUE, NAME));
        assertEquals(0, ItemMatchRule.bestMatchIndex(rules, PURPLE, "Redstone"));
        assertEquals(-1, ItemMatchRule.bestMatchIndex(rules, BLUE, null));
    }

    @Test void tiesPreserveFirstEntryAndLegacyOrder() {
        var rule = ItemMatchRule.itemType(PURPLE);
        assertEquals(0, ItemMatchRule.bestMatchIndex(List.of(rule, rule), PURPLE, NAME));
        assertEquals(1, ItemMatchRule.bestMatchIndex(
                List.of(ItemMatchRule.itemType(BLUE), rule), PURPLE, null));
        assertEquals(-1, ItemMatchRule.bestMatchIndex(List.of(), PURPLE, NAME));
    }

    @Test void differentlyNamedItemsOfSameTypeAreDistinctEntries() {
        var building = ItemMatchRule.itemTypeAndName(PURPLE, NAME);
        var redstone = ItemMatchRule.itemTypeAndName(PURPLE, "Redstone");
        assertNotEquals(building, redstone);
        assertEquals(0, ItemMatchRule.bestMatchIndex(List.of(building, redstone), PURPLE, NAME));
        assertEquals(1, ItemMatchRule.bestMatchIndex(List.of(building, redstone), PURPLE, "Redstone"));
    }

    @Test void invalidRuleShapesAreRejected() {
        assertThrows(NullPointerException.class, () -> ItemMatchRule.itemType(null));
        assertThrows(NullPointerException.class, () -> ItemMatchRule.customName(null));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemMatchRule(ItemMatchRule.Mode.ITEM_TYPE, PURPLE, NAME));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemMatchRule(ItemMatchRule.Mode.CUSTOM_NAME, PURPLE, NAME));
    }
}
