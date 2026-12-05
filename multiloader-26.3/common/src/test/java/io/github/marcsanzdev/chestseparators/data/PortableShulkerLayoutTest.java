package io.github.marcsanzdev.chestseparators.data;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

class PortableShulkerLayoutTest {
    private static final List<Integer> PAINT = List.of(-65536, 0, 0, 0, -16776961, 7, 0, 0, 0);

    @Test void equalityIsByValueAndNotObjectIdentity() {
        var first = new PortableShulkerLayout(Map.of(0, PAINT, 53, PAINT));
        var second = new PortableShulkerLayout(Map.of(53, new ArrayList<>(PAINT), 0, PAINT));
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new PortableShulkerLayout(Map.of(0, PAINT)));
    }

    @Test void componentsNeverShareMutableArraysOrLists() {
        var channels = new ArrayList<>(PAINT);
        var source = new HashMap<Integer, List<Integer>>();
        source.put(0, channels);
        var layout = new PortableShulkerLayout(source);
        channels.set(0, 42);
        source.clear();
        var editorA = layout.toVisual();
        var editorB = layout.toVisual();
        editorA.get(0)[0] = 0;
        assertEquals(-65536, editorB.get(0)[0]);
        assertEquals(PAINT, layout.slots().get(0));
        assertThrows(UnsupportedOperationException.class, () -> layout.slots().clear());
        assertThrows(UnsupportedOperationException.class, () -> layout.slots().get(0).set(0, 42));
        var fromArrays = PortableShulkerLayout.fromVisual(editorB);
        editorB.get(0)[0] = 17;
        assertEquals(layout, fromArrays);
    }

    @Test void emptyLayoutsIgnoreStalePaintSequences() {
        assertEquals(PortableShulkerLayout.EMPTY, new PortableShulkerLayout(
                Map.of(0, List.of(0, 0, 0, 0, 0, 19, 4, 3, 2))));
        assertTrue(PortableShulkerLayout.EMPTY.isEmpty());
    }

    @Test void layoutRoundTripsThroughPersistentCodecsIncludingExpandedSlots() {
        var layout = new PortableShulkerLayout(Map.of(0, PAINT, 53, PAINT));
        var nbt = PortableShulkerLayoutCodec.CODEC.encodeStart(NbtOps.INSTANCE, layout).getOrThrow();
        assertEquals(layout, PortableShulkerLayoutCodec.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow());
        var json = PortableShulkerLayoutCodec.CODEC.encodeStart(JsonOps.INSTANCE, layout).getOrThrow();
        assertEquals(layout, PortableShulkerLayoutCodec.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test void malformedDataIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PortableShulkerLayout(Map.of(-1, PAINT)));
        assertThrows(IllegalArgumentException.class, () -> new PortableShulkerLayout(Map.of(4096, PAINT)));
        assertThrows(IllegalArgumentException.class, () -> new PortableShulkerLayout(Map.of(0, List.of(1))));
        for (String json : List.of("{\"01\":[1,0,0,0,0,1,0,0,0]}", "{\"0\":[1]}", "{\"bad\":[1,0,0,0,0,1,0,0,0]}")) {
            assertTrue(PortableShulkerLayoutCodec.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).error().isPresent());
        }
    }
}
