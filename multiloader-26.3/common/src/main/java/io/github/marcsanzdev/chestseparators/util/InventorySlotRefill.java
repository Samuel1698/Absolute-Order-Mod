package io.github.marcsanzdev.chestseparators.util;

import io.github.marcsanzdev.chestseparators.data.ItemMatchRule;
import io.github.marcsanzdev.chestseparators.data.SlotWhitelist;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Refills dedicated MAIN inventory slots from unfiltered MAIN slots, without touching hotbar,
 * armor, offhand or other filtered sources. The same algorithm runs on an inventory snapshot
 * for the Push preview, so it can accurately predict the action without mutating live items.
 */
public final class InventorySlotRefill {
    private InventorySlotRefill() {}

    public static boolean refill(Inventory inventory, Map<Integer, SlotWhitelist> filters) {
        if (filters == null || filters.isEmpty()) return false;
        List<ItemStack> projected = new ArrayList<>(Inventory.INVENTORY_SIZE);
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            projected.add(inventory.getItem(i).copy());
        }
        if (!refillStacks(projected, filters, inventory::getMaxStackSize)) return false;
        for (int i = 9; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack before = inventory.getItem(i);
            ItemStack after = projected.get(i);
            if (before.getCount() != after.getCount()
                    || !ItemStack.isSameItemSameComponents(before, after)) {
                inventory.setItem(i, after);
            }
        }
        inventory.setChanged();
        return true;
    }

    /** Mutates ONLY the supplied copied stacks. Raw player inventory indices are used throughout. */
    public static boolean refillStacks(
            List<ItemStack> stacks,
            Map<Integer, SlotWhitelist> filters,
            ToIntFunction<ItemStack> inventoryMax) {
        return refillStacks(stacks, filters, inventoryMax, (source, target) -> {});
    }

    /** Report the exact source/target pairs to a caller replaying vanilla pickup clicks. */
    public static boolean refillStacks(List<ItemStack> stacks, Map<Integer, SlotWhitelist> filters,
            ToIntFunction<ItemStack> inventoryMax, java.util.function.BiConsumer<Integer, Integer> onMove) {
        if (filters == null || filters.isEmpty() || stacks.size() < Inventory.INVENTORY_SIZE) return false;
        boolean changed = false;
        // Named homes get first access to unfiltered stacks. At each specificity,
        // preserve the established partial-before-empty and raw-slot ordering.
        for (int specificity = 2; specificity >= 0; specificity--) {
            for (int target = 9; target < Inventory.INVENTORY_SIZE; target++) {
                SlotWhitelist filter = filters.get(target);
                ItemStack home = stacks.get(target);
                if (ItemStackFilterMatcher.specificity(filter, home) != specificity) continue;
                changed |= topUp(stacks, filters, target, home, inventoryMax, onMove);
            }
            for (int target = 9; target < Inventory.INVENTORY_SIZE; target++) {
                SlotWhitelist filter = filters.get(target);
                if (filter == null || !stacks.get(target).isEmpty()) continue;
                for (var rule : filter.matchingRules()) {
                    if (rule.mode().specificity() != specificity) continue;
                    int source = findSource(stacks, filters, target, rule, null);
                    if (source < 0) continue;
                    ItemStack extra = stacks.get(source);
                    int take = Math.min(extra.getCount(), Math.min(extra.getMaxStackSize(), inventoryMax.applyAsInt(extra)));
                    if (take <= 0) continue;
                    stacks.set(target, extra.copyWithCount(take));
                    extra.shrink(take);
                    stacks.set(source, extra.isEmpty() ? ItemStack.EMPTY : extra);
                    onMove.accept(source, target);
                    changed = true;
                    changed |= topUp(stacks, filters, target, stacks.get(target), inventoryMax, onMove);
                    break;
                }
            }
        }
        return changed;
    }

    private static boolean topUp(List<ItemStack> stacks, Map<Integer, SlotWhitelist> filters,
            int target, ItemStack home, ToIntFunction<ItemStack> inventoryMax,
            java.util.function.BiConsumer<Integer, Integer> onMove) {
        boolean changed = false;
        var rule = ItemStackFilterMatcher.matchedRule(filters.get(target), home);
        int limit = Math.min(home.getMaxStackSize(), inventoryMax.applyAsInt(home));
        while (home.getCount() < limit) {
            int source = findSource(stacks, filters, target, rule, home);
            if (source < 0) break;
            ItemStack extra = stacks.get(source);
            int take = Math.min(limit - home.getCount(), extra.getCount());
            if (take <= 0) break;
            home.grow(take);
            extra.shrink(take);
            stacks.set(source, extra.isEmpty() ? ItemStack.EMPTY : extra);
            stacks.set(target, home);
            onMove.accept(source, target);
            changed = true;
        }
        return changed;
    }

    private static int findSource(List<ItemStack> stacks, Map<Integer, SlotWhitelist> filters,
            int target, ItemMatchRule rule, ItemStack matching) {
        for (int raw = 9; raw < Inventory.INVENTORY_SIZE; raw++) {
            if (raw == target || filters.containsKey(raw)) continue;
            ItemStack candidate = stacks.get(raw);
            if (candidate.isEmpty() || !rule.equals(ItemStackFilterMatcher.matchedRule(filters.get(target), candidate))) continue;
            if (matching != null && !ItemStack.isSameItemSameComponents(matching, candidate)) continue;
            return raw;
        }
        return -1;
    }

}
