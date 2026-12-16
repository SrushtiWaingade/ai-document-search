package com.ai.docsearch.service;

import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.utils.IConstant;
import com.ai.docsearch.utils.TextUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs every query against the index, merges the hits and keeps the best ones.
 */
@Component
public class RetrievalService implements IConstant {

    @Autowired
    IndexService indexService;

    @Value("${search.max-snippets}")
    int maxSnippets;

    public List<Snippet> retrieve(List<String> queries, List<Long> documentIds) throws IOException {
        // Same sentence found by two queries: keep it once, with the higher score
        Map<String, Snippet> bestByKey = new LinkedHashMap<>();
        for (String query : queries) {
            for (Snippet snippet : indexService.search(query, documentIds, maxSnippets)) {
                String key = snippet.getDocId() + "|" + snippet.getText();
                Snippet existing = bestByKey.get(key);
                if (existing == null || snippet.getScore() > existing.getScore()) {
                    bestByKey.put(key, snippet);
                }
            }
        }

        List<Snippet> snippets = new ArrayList<>(bestByKey.values());
        snippets.sort(Comparator.comparing(Snippet::getScore).reversed());
        snippets = new ArrayList<>(snippets.subList(0, Math.min(maxSnippets, snippets.size())));
        for (Snippet snippet : snippets) {
            snippet.setText(TextUtils.truncate(snippet.getText(), MAX_SNIPPET_LENGTH));
        }
        return snippets;
    }
}
