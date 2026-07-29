package com.paramhunter.engine;

import org.junit.jupiter.api.Test;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ChunkSlicerTest {

    @Test
    void testSliceEvenDistribution() {
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < 100; i++) {
            params.put("param" + i, String.format("%06d", i));
        }

        List<Map<String, String>> chunks = ChunkSlicer.slice(params, 4);
        assertEquals(4, chunks.size());
        for (Map<String, String> chunk : chunks) {
            assertFalse(chunk.isEmpty());
        }
    }

    @Test
    void testSliceSingleChunk() {
        Map<String, String> params = Map.of("test", "000000");
        List<Map<String, String>> chunks = ChunkSlicer.slice(params, 1);
        assertEquals(1, chunks.size());
        assertEquals("000000", chunks.get(0).get("test"));
    }

    @Test
    void testSliceMoreChunksThanParams() {
        Map<String, String> params = Map.of("a", "1", "b", "2");
        List<Map<String, String>> chunks = ChunkSlicer.slice(params, 10);
        assertEquals(2, chunks.size());
    }

    @Test
    void testCalculateChunkSizeGet() {
        assertEquals(250, ChunkSlicer.calculateChunkSize(1000, true));
        assertEquals(125, ChunkSlicer.calculateChunkSize(250, true));
        assertEquals(1, ChunkSlicer.calculateChunkSize(2, true));
    }

    @Test
    void testCalculateChunkSizePost() {
        assertEquals(500, ChunkSlicer.calculateChunkSize(2000, false));
        assertEquals(250, ChunkSlicer.calculateChunkSize(500, false));
    }

    @Test
    void testCalculateChunkCount() {
        assertEquals(4, ChunkSlicer.calculateChunkCount(100, 25));
        assertEquals(1, ChunkSlicer.calculateChunkCount(10, 25));
        assertEquals(10, ChunkSlicer.calculateChunkCount(100, 10));
    }
}
