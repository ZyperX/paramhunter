package com.paramhunter.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ChunkSlicer {

    public static List<Map<String, String>> slice(Map<String, String> paramMap, int chunkCount) {
        if (chunkCount <= 0) chunkCount = 1;
        if (chunkCount > paramMap.size()) chunkCount = paramMap.size();

        List<Map.Entry<String, String>> entries = new ArrayList<>(paramMap.entrySet());
        int total = entries.size();
        int baseSize = total / chunkCount;
        int remainder = total % chunkCount;

        List<Map<String, String>> chunks = new ArrayList<>(chunkCount);
        int start = 0;
        for (int i = 0; i < chunkCount; i++) {
            int chunkSize = baseSize + (i < remainder ? 1 : 0);
            Map<String, String> chunk = new LinkedHashMap<>();
            for (int j = 0; j < chunkSize && start < total; j++) {
                Map.Entry<String, String> entry = entries.get(start++);
                chunk.put(entry.getKey(), entry.getValue());
            }
            chunks.add(chunk);
        }
        return chunks;
    }

    public static int calculateChunkSize(int wordlistSize, boolean isGet) {
        int defaultChunk = isGet ? 250 : 500;
        if (wordlistSize <= defaultChunk) {
            return Math.max(1, wordlistSize / 2);
        }
        return defaultChunk;
    }

    public static int calculateChunkCount(int wordlistSize, int chunkSize) {
        if (chunkSize <= 0) return 1;
        return (int) Math.ceil((double) wordlistSize / chunkSize);
    }
}
