package io.github.marcsanzdev.chestseparators.client.ui;

import io.github.marcsanzdev.chestseparators.data.ItemMatchRule;
import io.github.marcsanzdev.chestseparators.data.ItemMatchRuleStorage;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Display serialized editor entries without ever interpreting a named rule as a registry ID. */
public final class FilterEntryPresentation {
    private FilterEntryPresentation() {}

    public static Item item(String entry) {
        ItemMatchRule rule = ItemMatchRuleStorage.decodeEntry(entry);
        if (rule.itemId() == null) return Items.NAME_TAG;
        Identifier id = Identifier.tryParse(rule.itemId());
        if (id == null) return Items.AIR;
        Item item = BuiltInRegistries.ITEM.getValue(id);
        return item == null ? Items.AIR : item;
    }

    public static Component label(String entry) {
        ItemMatchRule rule = ItemMatchRuleStorage.decodeEntry(entry);
        if (rule.mode() == ItemMatchRule.Mode.CUSTOM_NAME) {
            return Component.translatable("gui.chestseparators.named_only_entry", rule.customName());
        }
        Item displayItem = item(entry);
        Component typeName = displayItem == Items.AIR && !"minecraft:air".equals(rule.itemId())
                ? Component.literal(rule.itemId()) : displayItem.getName(displayItem.getDefaultInstance());
        return switch (rule.mode()) {
            case ITEM_TYPE -> typeName;
            case ITEM_TYPE_AND_NAME -> Component.translatable("gui.chestseparators.named_type_entry",
                    rule.customName(), typeName);
            case CUSTOM_NAME -> Component.translatable("gui.chestseparators.named_only_entry", rule.customName());
        };
    }

    public static boolean matchesSearch(String entry, String search) {
        if (search.isEmpty()) return true;
        ItemMatchRule rule = ItemMatchRuleStorage.decodeEntry(entry);
        String normalized = search.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("#")) {
            return rule.itemId() != null && item(entry).builtInRegistryHolder().tags()
                    .anyMatch(t -> t.location().getPath().contains(normalized.substring(1)));
        }
        return label(entry).getString().toLowerCase(Locale.ROOT).contains(normalized);
    }
}
