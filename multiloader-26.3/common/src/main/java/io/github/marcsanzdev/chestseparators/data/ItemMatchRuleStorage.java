package io.github.marcsanzdev.chestseparators.data;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

/**
 * Ordered, versioned representation shared by the existing string-list NBT and
 * packet fields. Plain registry IDs retain their original representation. The
 * reserved prefix cannot occur in a Minecraft item identifier; names are
 * encoded independently so delimiters, spaces and Unicode survive round trips.
 */
public final class ItemMatchRuleStorage {
    private static final String PREFIX = "!ao-rule-v1:";
    private static final String RESERVED = "!ao-rule-";

    private ItemMatchRuleStorage() {}

    static List<String> encode(List<ItemMatchRule> rules) {
        return rules.stream().map(ItemMatchRuleStorage::encodeEntry).toList();
    }

    static List<ItemMatchRule> decode(List<String> entries) {
        return entries.stream().map(ItemMatchRuleStorage::decodeEntry).toList();
    }

    public static String encodeEntry(ItemMatchRule rule) {
        return switch (rule.mode()) {
            case ITEM_TYPE -> {
                if (rule.itemId().startsWith(RESERVED)) {
                    throw new IllegalArgumentException("Reserved item rule prefix");
                }
                yield rule.itemId();
            }
            case ITEM_TYPE_AND_NAME -> PREFIX + "type-name:" + encodeText(rule.itemId())
                    + ":" + encodeText(rule.customName());
            case CUSTOM_NAME -> PREFIX + "name:" + encodeText(rule.customName());
        };
    }

    public static ItemMatchRule decodeEntry(String entry) {
        if (!entry.startsWith(RESERVED)) return ItemMatchRule.itemType(entry);
        if (!entry.startsWith(PREFIX)) throw new IllegalArgumentException("Unknown item rule version");
        String[] parts = entry.substring(PREFIX.length()).split(":", -1);
        if (parts.length == 2 && parts[0].equals("name")) {
            return ItemMatchRule.customName(decodeText(parts[1]));
        }
        if (parts.length == 3 && parts[0].equals("type-name")) {
            return ItemMatchRule.itemTypeAndName(decodeText(parts[1]), decodeText(parts[2]));
        }
        throw new IllegalArgumentException("Invalid serialized item rule");
    }

    /** True for a named (or reserved future) entry, never for a registry ID. */
    public static boolean isNamedEntry(String entry) {
        return entry.startsWith(RESERVED);
    }

    private static String encodeText(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodeText(String value) {
        // Reject invalid UTF-8 instead of silently changing a filter's name.
        byte[] bytes = Base64.getUrlDecoder().decode(value);
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new IllegalArgumentException("Invalid UTF-8 in item rule", e);
        }
    }
}
