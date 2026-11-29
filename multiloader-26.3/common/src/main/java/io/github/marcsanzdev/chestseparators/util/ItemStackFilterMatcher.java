package io.github.marcsanzdev.chestseparators.util;

import io.github.marcsanzdev.chestseparators.data.ItemMatchRule;
import io.github.marcsanzdev.chestseparators.data.SlotWhitelist;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Shared Minecraft-side adapter for name-aware filter predicates. */
public final class ItemStackFilterMatcher {
    private ItemStackFilterMatcher() {}

    /**
     * Read only the real custom-name component, never the localized default item
     * name. Compare its plain text exactly (including case and whitespace).
     */
    public static String customName(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? null : name.getString();
    }

    public static boolean matches(ItemMatchRule rule, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return rule.matches(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), customName(stack));
    }

    public static ItemMatchRule matchedRule(SlotWhitelist filter, ItemStack stack) {
        if (filter == null) return null;
        int rank = bestMatchIndex(filter.matchingRules(), stack);
        return rank < 0 ? null : filter.matchingRules().get(rank);
    }

    public static int specificity(SlotWhitelist filter, ItemStack stack) {
        var rule = matchedRule(filter, stack);
        return rule == null ? -1 : rule.mode().specificity();
    }

    public static boolean matches(SlotWhitelist filter, ItemStack stack) {
        return matchedRule(filter, stack) != null;
    }

    /** Group packing uses the user's configured rule order, with unmatched stacks last. */
    public static int packingRank(SlotWhitelist filter, ItemStack stack) {
        int rank = bestMatchIndex(filter.matchingRules(), stack);
        return rank < 0 ? Integer.MAX_VALUE : rank;
    }

    /** Count a stack toward exactly one winning rule, including for name-only rules across item types. */
    public static int countForRule(ItemMatchRule rule, SlotWhitelist filter, ItemStack stack) {
        return rule != null && stack != null && rule.equals(matchedRule(filter, stack)) ? stack.getCount() : 0;
    }

    public static int bestMatchIndex(List<ItemMatchRule> rules, ItemStack stack) {
        if (stack.isEmpty()) return -1;
        return ItemMatchRule.bestMatchIndex(
                rules, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), customName(stack));
    }
}
