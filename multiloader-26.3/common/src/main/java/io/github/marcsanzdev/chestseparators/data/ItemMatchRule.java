package io.github.marcsanzdev.chestseparators.data;

import java.util.List;
import java.util.Objects;

/**
 * One ordered filter entry. A rule describes only the item identity to match, not
 * the entire stack: count, enchantments, contents and other components are not
 * part of this predicate. Actual stack merging must still use vanilla's checks.
 */
public record ItemMatchRule(Mode mode, String itemId, String customName) {
    public enum Mode {
        ITEM_TYPE(0),
        ITEM_TYPE_AND_NAME(2),
        CUSTOM_NAME(1);

        private final int specificity;

        Mode(int specificity) {
            this.specificity = specificity;
        }

        public int specificity() {
            return specificity;
        }
    }

    public ItemMatchRule {
        Objects.requireNonNull(mode, "mode");
        if (mode == Mode.CUSTOM_NAME) {
            if (itemId != null) throw new IllegalArgumentException("Name-only rules cannot constrain item type");
        } else {
            Objects.requireNonNull(itemId, "itemId");
        }
        if (mode == Mode.ITEM_TYPE) {
            if (customName != null) throw new IllegalArgumentException("Type-only rules cannot constrain custom name");
        } else {
            Objects.requireNonNull(customName, "customName");
        }
    }

    public static ItemMatchRule itemType(String itemId) {
        return new ItemMatchRule(Mode.ITEM_TYPE, itemId, null);
    }

    public static ItemMatchRule itemTypeAndName(String itemId, String customName) {
        return new ItemMatchRule(Mode.ITEM_TYPE_AND_NAME, itemId, customName);
    }

    public static ItemMatchRule customName(String customName) {
        return new ItemMatchRule(Mode.CUSTOM_NAME, null, customName);
    }

    /** A null candidate name means the stack has no custom-name component. */
    public boolean matches(String candidateItemId, String candidateCustomName) {
        if (candidateItemId == null) return false;
        return switch (mode) {
            case ITEM_TYPE -> itemId.equals(candidateItemId);
            case ITEM_TYPE_AND_NAME -> itemId.equals(candidateItemId) && customName.equals(candidateCustomName);
            case CUSTOM_NAME -> customName.equals(candidateCustomName);
        };
    }

    /**
     * Resolve overlapping rules to a single entry: type + name, name only, then
     * type only. Within the same specificity, retain the player's list order.
     * Return -1 if no rule matches. This is also the intended identity for
     * counting retention independently per entry, rather than double-counting.
     */
    public static int bestMatchIndex(List<ItemMatchRule> rules, String itemId, String customName) {
        int best = -1;
        int specificity = -1;
        for (int i = 0; i < rules.size(); i++) {
            ItemMatchRule rule = rules.get(i);
            if (rule.mode.specificity() > specificity && rule.matches(itemId, customName)) {
                best = i;
                specificity = rule.mode.specificity();
            }
        }
        return best;
    }
}
