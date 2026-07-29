package com.paramhunter.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class WordlistLoader {

    public static List<String> loadWordlist(String resourcePath) throws IOException {
        List<String> words = new ArrayList<>();
        try (InputStream is = WordlistLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Wordlist not found: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty()) {
                        words.add(trimmed);
                    }
                }
            }
        }
        return words;
    }

    public static List<String> loadWordlistFromFile(String filePath) throws IOException {
        List<String> words = new ArrayList<>();
        List<String> lines = Files.readAllLines(Path.of(filePath));
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                words.add(trimmed);
            }
        }
        return words;
    }

    public static int countLines(String resourcePath) throws IOException {
        int count = 0;
        try (InputStream is = WordlistLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) return 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
                while (reader.readLine() != null) count++;
            }
        }
        return count;
    }

    public static final String SMALL_WORDLIST = "/wordlists/params_small.txt";
    public static final String MEDIUM_WORDLIST = "/wordlists/params_medium.txt";
    public static final String LARGE_WORDLIST = "/wordlists/params_large.txt";
}
