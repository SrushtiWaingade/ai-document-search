package com.ai.docsearch.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextUtils {

    private static final Set<String> STOPWORDS = Set.of("the", "and", "for", "are", "was", "what", "when", "where",
            "which", "who", "why", "how", "many", "much", "does", "can", "get", "has", "have", "with", "about",
            "this", "that", "from", "our", "your", "my", "per", "any", "there", "should", "will", "would");

    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private TextUtils() {
    }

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

    public static List<String> keywords(String text) {
        List<String> keywords = new ArrayList<>();
        if (text == null) {
            return keywords;
        }
        for (String word : text.toLowerCase().split("[^a-z0-9]+")) {
            if (word.length() > 2 && !STOPWORDS.contains(word)) {
                keywords.add(word);
            }
        }
        return keywords;
    }

    public static List<Integer> numbers(String text) {
        List<Integer> numbers = new ArrayList<>();
        Matcher matcher = NUMBER.matcher(text);
        while (matcher.find()) {
            numbers.add(Integer.parseInt(matcher.group()));
        }
        return numbers;
    }
}