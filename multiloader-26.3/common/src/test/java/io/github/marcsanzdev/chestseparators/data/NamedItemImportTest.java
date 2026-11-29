package io.github.marcsanzdev.chestseparators.data;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NamedItemImportTest {
    private static final String BOX = "minecraft:purple_shulker_box";
    private static final String ARROW = "minecraft:arrow";
    private static ItemMatchRule box(String name) { return ItemMatchRule.itemTypeAndName(BOX, name); }

    @Test void unnamedItemsDoNotPrompt() {
        var draft = new NamedItemImport(List.of(ItemMatchRule.itemType(ARROW), ItemMatchRule.itemType(ARROW)));
        assertNull(draft.current());
        assertEquals(0, draft.namedCount());
        assertEquals(List.of(ARROW), draft.additionsTo(List.of()));
    }

    @Test void eachNamedModeUsesTheSelectedIdentity() {
        for (var mode : ItemMatchRule.Mode.values()) {
            var draft = new NamedItemImport(List.of(box(" XX ")));
            draft.choose(mode);
            var rule = ItemMatchRuleStorage.decodeEntry(draft.additionsTo(List.of()).getFirst());
            assertEquals(mode, rule.mode());
            assertEquals(mode == ItemMatchRule.Mode.CUSTOM_NAME ? null : BOX, rule.itemId());
            assertEquals(mode == ItemMatchRule.Mode.ITEM_TYPE ? null : " XX ", rule.customName());
        }
    }

    @Test void differentlyNamedBoxesRemainDistinctAndOrdered() {
        var draft = new NamedItemImport(List.of(box("XX"), box("YY"), box("XX"), ItemMatchRule.itemType(ARROW)));
        assertEquals(2, draft.namedCount());
        assertEquals(box("XX"), draft.current());
        assertEquals(1, draft.namedPosition());
        draft.choose(ItemMatchRule.Mode.ITEM_TYPE_AND_NAME);
        assertEquals(box("YY"), draft.current());
        assertEquals(2, draft.namedPosition());
        draft.choose(ItemMatchRule.Mode.CUSTOM_NAME);
        assertNull(draft.current());
        assertEquals(List.of(box("XX"), ItemMatchRule.customName("YY"), ItemMatchRule.itemType(ARROW)),
                draft.additionsTo(List.of()).stream().map(ItemMatchRuleStorage::decodeEntry).toList());
    }

    @Test void duplicateModesDoNotDuplicateExistingEntries() {
        var draft = new NamedItemImport(List.of(box("XX"), box("YY"), ItemMatchRule.itemType(BOX)));
        draft.choose(ItemMatchRule.Mode.ITEM_TYPE);
        draft.choose(ItemMatchRule.Mode.ITEM_TYPE);
        assertEquals(List.of(BOX), draft.additionsTo(List.of()));
        assertEquals(List.of(), draft.additionsTo(List.of(BOX)));
    }

    @Test void exactNamedRuleCanCoexistWithExistingTypeRule() {
        var draft = new NamedItemImport(List.of(box("XX")));
        draft.choose(ItemMatchRule.Mode.ITEM_TYPE_AND_NAME);
        assertEquals(List.of(ItemMatchRuleStorage.encodeEntry(box("XX"))), draft.additionsTo(List.of(BOX)));
        assertEquals(List.of(), draft.additionsTo(List.of(ItemMatchRuleStorage.encodeEntry(box("XX")))));
    }

    @Test void partialOrCanceledImportCannotMutateExistingEntries() {
        var existing = new ArrayList<>(List.of(ARROW));
        var draft = new NamedItemImport(List.of(box("XX"), box("YY")));
        draft.choose(ItemMatchRule.Mode.CUSTOM_NAME);
        assertThrows(IllegalStateException.class, () -> draft.additionsTo(existing));
        assertEquals(List.of(ARROW), existing);
        // Cancel means discard the transaction. Even a completed transaction returns additions, not mutations.
        var completed = new NamedItemImport(List.of(box("ZZ")));
        completed.choose(ItemMatchRule.Mode.CUSTOM_NAME);
        assertEquals(1, completed.additionsTo(existing).size());
        assertEquals(List.of(ARROW), existing);
    }

    @Test void serializedNamedDraftIsRecognizedWithoutTreatingItAsARegistryId() {
        assertFalse(ItemMatchRuleStorage.isNamedEntry(BOX));
        assertTrue(ItemMatchRuleStorage.isNamedEntry(ItemMatchRuleStorage.encodeEntry(box("XX"))));
        assertTrue(ItemMatchRuleStorage.isNamedEntry(ItemMatchRuleStorage.encodeEntry(ItemMatchRule.customName("XX"))));
    }
}
