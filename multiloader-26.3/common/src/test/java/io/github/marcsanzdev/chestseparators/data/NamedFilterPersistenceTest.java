package io.github.marcsanzdev.chestseparators.data;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class NamedFilterPersistenceTest {
    private static final String PURPLE = "minecraft:purple_shulker_box";
    private static final String BLUE = "minecraft:blue_shulker_box";
    private static final List<ItemMatchRule> RULES = List.of(
            ItemMatchRule.itemType(PURPLE),
            ItemMatchRule.itemTypeAndName(PURPLE, "  XX: 建材 📦  "),
            ItemMatchRule.customName("XX"),
            ItemMatchRule.itemTypeAndName(PURPLE, "Redstone"),
            ItemMatchRule.itemType(BLUE));

    private static SlotWhitelist named() {
        return SlotWhitelist.fromRules(UUID.randomUUID(), RULES, true, false, true, 16);
    }

    @Test void mixedRulesRoundTripWithoutBroadeningOrReordering() {
        SlotWhitelist filter = named();
        assertEquals(RULES, filter.matchingRules());
        assertEquals(List.of(PURPLE, BLUE), filter.allowedItems());
        assertEquals(PURPLE, filter.serializedRules().get(0));
        assertEquals(BLUE, filter.serializedRules().get(4));
        assertEquals(filter, SlotWhitelist.fromSerializedRules(filter.groupId(), filter.serializedRules(),
                true, false, true, 16));
    }

    @Test void legacyEntriesRemainExactlyTheSameOnDiskAndWire() {
        List<String> ids = List.of(PURPLE, BLUE, PURPLE);
        SlotWhitelist filter = new SlotWhitelist(UUID.randomUUID(), ids, false, true, false, 0);
        assertEquals(ids, filter.serializedRules());
        assertEquals(ids.stream().map(ItemMatchRule::itemType).toList(), filter.matchingRules());
        assertEquals(filter, SlotWhitelist.fromSerializedRules(filter.groupId(), ids, false, true, false, 0));
    }

    @Test void malformedOrUnknownRuleEntriesAreRejected() {
        for (String entry : List.of("!ao-rule-v2:name:WA", "!ao-rule-v1:name:%%%",
                "!ao-rule-v1:type-name:WA", "!ao-rule-v1:name:_w", "!ao-rule-v1:unknown:WA")) {
            assertThrows(IllegalArgumentException.class, () -> ItemMatchRuleStorage.decode(List.of(entry)));
        }
    }

    @Test void filterRulesAndLegacyProjectionAreImmutable() {
        var mutable = new ArrayList<>(RULES);
        var filter = SlotWhitelist.fromRules(UUID.randomUUID(), mutable, true, false, true, 16);
        mutable.clear();
        assertEquals(RULES, filter.matchingRules());
        assertThrows(UnsupportedOperationException.class, () -> filter.matchingRules().clear());
        assertThrows(UnsupportedOperationException.class, () -> filter.allowedItems().clear());
    }

    @Test void persistentCodecsPreserveAllRulesAndSlotIndices() {
        var filters = Map.of(0, named(), 53, named());
        var encoded = SlotWhitelist.MAP_CODEC.encodeStart(NbtOps.INSTANCE, filters).getOrThrow();
        assertEquals(filters, SlotWhitelist.MAP_CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow());
        var json = SlotWhitelist.MAP_CODEC.encodeStart(JsonOps.INSTANCE, filters).getOrThrow();
        assertEquals(filters, SlotWhitelist.MAP_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test void oldPersistentCodecShapeLoadsWithoutTargetCount() {
        var original = new SlotWhitelist(UUID.randomUUID(), List.of(PURPLE), false, true, false, 0);
        var json = SlotWhitelist.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow().getAsJsonObject();
        json.remove("target_count");
        assertEquals(PURPLE, json.getAsJsonArray("allowed_items").get(0).getAsString());
        assertEquals(original, SlotWhitelist.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test void localNbtFormatUsedByPresetsAndInventoryRoundTrips() {
        var filter = named();
        assertEquals(filter, ChestConfigManager.readWhitelistTag(ChestConfigManager.writeWhitelistTag(filter)));
        var old = new CompoundTag();
        old.putString("GroupId", filter.groupId().toString());
        var items = new ListTag();
        items.add(StringTag.valueOf(PURPLE));
        old.put("AllowedItems", items);
        assertEquals(new SlotWhitelist(filter.groupId(), List.of(PURPLE), true, true, true, 0),
                ChestConfigManager.readWhitelistTag(old));
    }

    @Test void packetCodecRoundTripsAdjacentLegacyAndNamedFilters() {
        var named = named();
        var legacy = new SlotWhitelist(UUID.randomUUID(), List.of(BLUE), false, false, true, 32);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            SlotWhitelist.PACKET_CODEC.encode(buf, legacy);
            SlotWhitelist.PACKET_CODEC.encode(buf, named);
            assertEquals(legacy, SlotWhitelist.PACKET_CODEC.decode(buf));
            assertEquals(named, SlotWhitelist.PACKET_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test void clipboardAndUndoRedoPreserveNamedRules() {
        var manager = ChestConfigManager.getInstance();
        var filter = named();
        manager.clearCurrentConfig();
        manager.setCurrentWhitelists(Map.of(4, filter, 5, filter));
        manager.copyWhitelistsToClipboard();
        manager.saveWhitelistSnapshot();
        manager.setCurrentWhitelists(Map.of());
        manager.undoWhitelist();
        assertEquals(filter, manager.getCurrentWhitelists().get(4));
        manager.redoWhitelist();
        assertTrue(manager.getCurrentWhitelists().isEmpty());
        manager.pasteWhitelistsFromClipboard();
        var pasted = manager.getCurrentWhitelists().get(4);
        assertNotEquals(filter.groupId(), pasted.groupId());
        assertEquals(pasted.groupId(), manager.getCurrentWhitelists().get(5).groupId());
        assertEquals(filter.withGroupId(pasted.groupId()), pasted);
        manager.clearCurrentConfig();
        manager.setCurrentWhitelists(Map.of());
    }
}
