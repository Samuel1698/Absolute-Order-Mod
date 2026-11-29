package io.github.marcsanzdev.chestseparators.util;

import io.github.marcsanzdev.chestseparators.data.SlotWhitelist;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import net.minecraft.world.item.ItemStack;

/** Shared planner for automatic container insertion and the Pull preview. Mutates only supplied copies. */
public final class FilteredTransfer {
    private FilteredTransfer() {}

    /**
     * Within each specificity, merge identical stacks first, then fill empty slots in group order.
     * Shift-Pull may spill into unreserved slots and bypass the retention cap; it still cannot
     * insert into an active filter that rejects the stack. Ordinary deposits never spill.
     */
    public static int insert(List<ItemStack> state, Map<Integer, SlotWhitelist> filters,
            ItemStack incoming, ToIntFunction<ItemStack> maxSize,
            BiPredicate<Integer, ItemStack> canPlace, boolean spill, boolean cap) {
        if (incoming.isEmpty()) return 0;
        if (filters == null) filters = Map.of();
        final Map<Integer, SlotWhitelist> rules = filters;
        List<Integer> candidates = new ArrayList<>();
        for (int slot = 0; slot < state.size(); slot++) {
            SlotWhitelist filter = rules.get(slot);
            ItemStack existing = state.get(slot);
            if (!canPlace.test(slot, incoming)) continue;
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, incoming)) continue;
            if (ItemStackFilterMatcher.matches(filter, incoming)) {
                candidates.add(slot);
            } else if (spill && (filter == null || !active(filter))) {
                candidates.add(slot);
            }
        }
        // Preserve the legacy merge-first and raw-slot order within equal specificity.
        candidates.sort(Comparator.<Integer>comparingInt(slot ->
                        ItemStackFilterMatcher.specificity(rules.get(slot), incoming)).reversed()
                .thenComparingInt(slot -> state.get(slot).isEmpty() ? 1 : 0)
                .thenComparingInt(slot -> state.get(slot).isEmpty()
                        ? FilterPriority.slotPreference(rules, slot, incoming) : 0)
                .thenComparingInt(slot -> slot));
        int remaining = incoming.getCount();
        for (int slot : candidates) {
            if (remaining <= 0) break;
            ItemStack existing = state.get(slot);
            int room = Math.min(incoming.getMaxStackSize(), maxSize.applyAsInt(incoming)) - existing.getCount();
            if (cap) room = Math.min(room, inboundRoom(state, rules, slot, incoming));
            int move = Math.min(remaining, room);
            if (move <= 0) continue;
            state.set(slot, incoming.copyWithCount(existing.getCount() + move));
            remaining -= move;
        }
        return incoming.getCount() - remaining;
    }

    private static boolean active(SlotWhitelist filter) {
        return filter.allowManual() || filter.allowShift() || filter.allowHopper();
    }

    private static int inboundRoom(List<ItemStack> state, Map<Integer, SlotWhitelist> filters,
            int dest, ItemStack stack) {
        SlotWhitelist filter = filters.get(dest);
        if (filter == null || filter.targetCount() <= 0 || filter.groupId() == null) return Integer.MAX_VALUE;
        var rule = ItemStackFilterMatcher.matchedRule(filter, stack);
        int held = 0;
        for (var entry : filters.entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= state.size() || !filter.groupId().equals(entry.getValue().groupId())) continue;
            held += ItemStackFilterMatcher.countForRule(rule, entry.getValue(), state.get(slot));
        }
        return InventoryTransferPolicy.inboundRoom(filter.targetCount(), held);
    }
}
