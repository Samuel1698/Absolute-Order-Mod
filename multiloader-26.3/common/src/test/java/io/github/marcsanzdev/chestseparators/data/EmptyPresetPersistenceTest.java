package io.github.marcsanzdev.chestseparators.data;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EmptyPresetPersistenceTest {
    @TempDir Path temp;

    private static CompoundTag read(Path file) throws IOException {
        return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
    }

    private static void assertEmptyPreset(Path file) throws IOException {
        assertTrue(Files.isRegularFile(file));
        CompoundTag root = read(file);
        assertTrue(root.getInt("Version").isPresent());
        assertFalse(root.contains("Separators"));
        assertFalse(root.contains("Whitelists"));
    }

    @Test void blankInventoryAndChestPresetsRemainSaved() throws IOException {
        for (String name : List.of("inventory_preset_6.json", "chest_preset_27_6.json", "chest_preset_54_6.json")) {
            Path file = temp.resolve(name);
            ChestConfigManager.writePresetData(Map.of(), Map.of(), null, file);
            assertEmptyPreset(file);
            assertTrue(read(file).getString("Name").isEmpty());
        }
    }

    @Test void overwritingWithBlankRemovesOldDataButKeepsName() throws IOException {
        Path file = temp.resolve("inventory_preset_6.json");
        SlotWhitelist filter = new SlotWhitelist(UUID.randomUUID(), List.of("minecraft:arrow"), true, true, true, 1);
        ChestConfigManager.writePresetData(Map.of(9, new int[] {1,0,0,0,0,0,0,0,0}),
                Map.of(9, filter), "Reset", file);
        CompoundTag original = read(file);
        assertTrue(original.contains("Separators"));
        assertTrue(original.contains("Whitelists"));
        ChestConfigManager.writePresetData(Map.of(), Map.of(), "Reset", file);
        assertEmptyPreset(file);
        assertEquals("Reset", read(file).getString("Name").orElseThrow());
    }

    @Test void namingAndClearingNameDoNotDeleteBlankPreset() throws IOException {
        Path file = temp.resolve("chest_preset_54_6.json");
        ChestConfigManager.writePresetData(Map.of(), Map.of(), "No filters", file);
        assertEquals("No filters", read(file).getString("Name").orElseThrow());
        ChestConfigManager.writePresetData(Map.of(), Map.of(), "", file);
        assertEmptyPreset(file);
        assertTrue(read(file).getString("Name").isEmpty());
    }

    @Test void clearingAnActiveConfigurationStillDeletesItsFile() throws IOException {
        Path file = temp.resolve("player_inventory.dat");
        ChestConfigManager.writeRawData(Map.of(9, new int[] {1,0,0,0,0,0,0,0,0}), Map.of(), file);
        assertTrue(Files.isRegularFile(file));
        ChestConfigManager.writeRawData(Map.of(), Map.of(), file);
        assertFalse(Files.exists(file));
    }
}
