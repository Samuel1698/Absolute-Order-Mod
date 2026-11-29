package io.github.marcsanzdev.chestseparators.data;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Transactional import: unnamed entries need no choice; named candidates are chosen one at a time. */
public final class NamedItemImport {
    private final List<ItemMatchRule> candidates;
    private final List<ItemMatchRule> chosen = new ArrayList<>();
    private int next;
    private int namedChosen;
    private final int namedCount;

    public NamedItemImport(List<ItemMatchRule> extracted) {
        candidates = List.copyOf(new LinkedHashSet<>(extracted));
        namedCount = (int) candidates.stream().filter(r -> r.customName() != null).count();
        for (ItemMatchRule rule : candidates) {
            if (rule.itemId() == null) throw new IllegalArgumentException("Extraction requires an item type");
        }
        advanceUnnamed();
    }

    private void advanceUnnamed() {
        while (next < candidates.size() && candidates.get(next).customName() == null) {
            chosen.add(candidates.get(next++));
        }
    }

    public ItemMatchRule current() {
        return next == candidates.size() ? null : candidates.get(next);
    }

    public int namedCount() { return namedCount; }
    public int namedPosition() { return namedChosen + 1; }

    public void choose(ItemMatchRule.Mode mode) {
        ItemMatchRule candidate = current();
        if (candidate == null) throw new IllegalStateException("Import complete");
        chosen.add(switch (mode) {
            case ITEM_TYPE -> ItemMatchRule.itemType(candidate.itemId());
            case ITEM_TYPE_AND_NAME -> ItemMatchRule.itemTypeAndName(candidate.itemId(), candidate.customName());
            case CUSTOM_NAME -> ItemMatchRule.customName(candidate.customName());
        });
        next++;
        namedChosen++;
        advanceUnnamed();
    }

    /** Call only when every choice has been made. Abandoning the object cancels the entire import. */
    public List<String> additionsTo(List<String> existing) {
        if (current() != null) throw new IllegalStateException("Import still awaiting a choice");
        var unique = new LinkedHashSet<>(existing);
        List<String> additions = new ArrayList<>();
        for (ItemMatchRule rule : chosen) {
            String entry = ItemMatchRuleStorage.encodeEntry(rule);
            if (unique.add(entry)) additions.add(entry);
        }
        return additions;
    }
}
