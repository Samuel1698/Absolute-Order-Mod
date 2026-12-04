package io.github.marcsanzdev.chestseparators.data;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LegacyShulkerFileTest {
    @TempDir Path temp;

    @Test void confirmedMigrationBacksUpExactBytesAndKeepsOriginal() throws IOException {
        Path file = temp.resolve("shulker.dat");
        Map<Integer, int[]> visual = Map.of(0, new int[] {-1,0,0,0,0,5,0,0,0});
        ChestConfigManager.writeRawData(visual, Map.of(), file);
        byte[] original = Files.readAllBytes(file);
        var expected = PortableShulkerLayout.fromVisual(visual).normalized();
        assertEquals(expected, ChestConfigManager.prepareLegacyShulkerMigration(file, expected, true));
        assertArrayEquals(original, Files.readAllBytes(file));
        try (var entries = Files.list(temp)) {
            var backups = entries.filter(p -> p.toString().endsWith(".migration-backup")).toList();
            assertEquals(1, backups.size());
            assertArrayEquals(original, Files.readAllBytes(backups.get(0)));
        }
    }

    @Test void missingFileRequiresAnEmptyVisibleLayout() throws IOException {
        Path file = temp.resolve("missing.dat");
        assertEquals(PortableShulkerLayout.EMPTY, ChestConfigManager.prepareLegacyShulkerMigration(
                file, PortableShulkerLayout.EMPTY, true));
        var nonempty = PortableShulkerLayout.fromVisual(Map.of(0, new int[]{-1,0,0,0,0,0,0,0,0}));
        assertThrows(IOException.class, () -> ChestConfigManager.prepareLegacyShulkerMigration(file, nonempty, false));
    }

    @Test void malformedLayoutIsNotInterpretedAsEmpty() throws IOException {
        Path file = temp.resolve("malformed.dat");
        CompoundTag root = new CompoundTag();
        CompoundTag visual = new CompoundTag();
        visual.putIntArray("0", new int[] {1,2,3});
        root.put("Separators", visual);
        NbtIo.writeCompressed(root, file);
        assertThrows(IOException.class, () -> ChestConfigManager.prepareLegacyShulkerMigration(
                file, PortableShulkerLayout.EMPTY, false));
    }

    @Test void legacyFourChannelFilesCanBeConverted() throws IOException {
        Path file = temp.resolve("old.dat");
        CompoundTag root = new CompoundTag();
        CompoundTag visual = new CompoundTag();
        visual.putIntArray("0", new int[]{-1,0,0,0});
        root.put("Separators", visual);
        NbtIo.writeCompressed(root, file);
        var expected = PortableShulkerLayout.fromVisual(Map.of(0, new int[]{-1,0,0,0,0,0,0,0,0}));
        assertEquals(expected.normalized(), ChestConfigManager.prepareLegacyShulkerMigration(file, expected, false));
    }
}
