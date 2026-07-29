package com.paramhunter.ui;

import com.paramhunter.model.ScanConfig;
import com.paramhunter.util.WordlistLoader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class WordlistManager {

    public List<String> loadWordlist(ScanConfig config) throws IOException {
        return switch (config.getWordlistSize()) {
            case SMALL -> WordlistLoader.loadWordlist(WordlistLoader.SMALL_WORDLIST);
            case MEDIUM -> WordlistLoader.loadWordlist(WordlistLoader.MEDIUM_WORDLIST);
            case LARGE -> WordlistLoader.loadWordlist(WordlistLoader.LARGE_WORDLIST);
            case CUSTOM -> {
                String customPath = config.getCustomWordlistPath();
                if (customPath != null && !customPath.isEmpty()) {
                    yield WordlistLoader.loadWordlistFromFile(customPath);
                }
                yield WordlistLoader.loadWordlist(WordlistLoader.MEDIUM_WORDLIST);
            }
        };
    }

    public List<String> getWordlistInfo() {
        List<String> info = new ArrayList<>();
        try {
            info.add("Small: " + WordlistLoader.countLines(WordlistLoader.SMALL_WORDLIST) + " params");
            info.add("Medium: " + WordlistLoader.countLines(WordlistLoader.MEDIUM_WORDLIST) + " params");
            info.add("Large: " + WordlistLoader.countLines(WordlistLoader.LARGE_WORDLIST) + " params");
        } catch (IOException e) {
            info.add("Error reading wordlists");
        }
        return info;
    }
}
