package com.ai.docsearch.utils;

import java.util.ArrayList;
import java.util.List;

public class TextUtils {

    private TextUtils() {
    }

    /**
     * Splits text into trimmed sentences. A sentence ends at . ! ? or a new line.
     */
    public static List<String> sentences(String text) {
        List<String> sentences = new ArrayList<>();
        if (text == null) {
            return sentences;
        }
        for (String line : text.split("\\R")) {
            for (String sentence : line.split("(?<=[.!?])\\s+")) {
                if (!sentence.isBlank()) {
                    sentences.add(sentence.trim());
                }
            }
        }
        return sentences;
    }

    public static String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }
}