// MOCK LLM - offline rules, no network
package com.ai.docsearch.service.llm.mock;

import com.ai.docsearch.models.Evidence;
import com.ai.docsearch.models.LlmAnalysis;
import com.ai.docsearch.models.SearchPlan;
import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.service.llm.ILlmService;
import com.ai.docsearch.service.llm.LlmException;
import com.ai.docsearch.utils.IConstant;
import com.ai.docsearch.utils.TextUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "mock")
public class MockLlmServiceImpl implements ILlmService, IConstant {

    private static final String FAIL_MARKER = "#fail";

    private static final Map<String, String> SYNONYMS = Map.of(
            "vacation", "leave",
            "holiday", "leave",
            "notebook", "laptop",
            "computer", "laptop",
            "trip", "travel");

    @Override
    public String getProviderName() {
        return LLM_PROVIDER_MOCK;
    }

    @Override
    public SearchPlan plan(String question, List<String> docTitles) {
        failIfAsked(question);
        if (TextUtils.keywords(question).isEmpty()) {
            return new SearchPlan("Which topic do you mean? Documents available: " + String.join(", ", docTitles), List.of());
        }
        return new SearchPlan("", List.of(question));
    }

    @Override
    public LlmAnalysis analyze(String question, List<Snippet> snippets) {
        failIfAsked(question);
        List<String> keywords = TextUtils.keywords(question);

        // per document, keep matching snippet where keywords sit closest together
        Map<Long, Snippet> best = new LinkedHashMap<>();
        Map<Long, Integer> bestSpan = new HashMap<>();
        for (Snippet snippet : snippets) {
            int span = keywordSpan(snippet.getText(), keywords);
            Integer current = bestSpan.get(snippet.getDocId());
            if (span >= 0 && (current == null || span < current)) {
                best.put(snippet.getDocId(), snippet);
                bestSpan.put(snippet.getDocId(), span);
            }
        }
        List<Evidence> evidence = new ArrayList<>();
        for (Snippet snippet : best.values()) {
            evidence.add(new Evidence(snippet.getDocId(), snippet.getDocTitle(), snippet.getText()));
        }

        LlmAnalysis analysis = new LlmAnalysis();
        analysis.setEvidence(evidence);
        analysis.setConflicts(findConflicts(evidence));
        analysis.setMissingInfo(new ArrayList<>());
        analysis.setFollowUpQueries(new ArrayList<>());

        if (evidence.isEmpty()) {
            analysis.setAnswerable(false);
            analysis.setConclusion("No snippet mentions all of: " + String.join(", ", keywords));
            analysis.getMissingInfo().add("text mentioning " + String.join(", ", keywords));
            analysis.setNextAction("");
            analysis.setReasoning("mock: no snippet contains every keyword");
            String synonymQuery = withSynonyms(keywords);
            if (!synonymQuery.equals(String.join(" ", keywords))) {
                analysis.getFollowUpQueries().add(synonymQuery);
            }
            return analysis;
        }

        analysis.setAnswerable(true);
        analysis.setConclusion(evidence.get(0).getDocTitle() + " says: " + evidence.get(0).getQuote());
        analysis.setNextAction(analysis.getConflicts().isEmpty() ? "" : "Check with the document owners which document is current");
        analysis.setReasoning("mock: " + evidence.size() + " documents mention " + String.join(", ", keywords));
        return analysis;
    }

    // distance in words between first and last keyword, -1 if a keyword is missing
    private int keywordSpan(String text, List<String> keywords) {
        if (keywords.isEmpty()) {
            return -1;
        }
        String[] words = text.toLowerCase().split("[^a-z0-9]+");
        int first = Integer.MAX_VALUE;
        int last = -1;
        for (String keyword : keywords) {
            int position = position(words, keyword, SYNONYMS.get(keyword));
            if (position < 0) {
                return -1;
            }
            first = Math.min(first, position);
            last = Math.max(last, position);
        }
        return last - first;
    }

    private int position(String[] words, String keyword, String synonym) {
        for (int i = 0; i < words.length; i++) {
            if (words[i].startsWith(keyword) || (synonym != null && words[i].startsWith(synonym))) {
                return i;
            }
        }
        return -1;
    }

    // documents disagree when their first numbers differ
    private List<String> findConflicts(List<Evidence> evidence) {
        List<String> conflicts = new ArrayList<>();
        if (evidence.size() < 2) {
            return conflicts;
        }
        Evidence first = evidence.get(0);
        List<Integer> firstNumbers = TextUtils.numbers(first.getQuote());
        for (Evidence other : evidence.subList(1, evidence.size())) {
            List<Integer> otherNumbers = TextUtils.numbers(other.getQuote());
            if (!firstNumbers.isEmpty() && !otherNumbers.isEmpty() && !firstNumbers.get(0).equals(otherNumbers.get(0))) {
                conflicts.add(first.getDocTitle() + " says " + firstNumbers.get(0) + ", "
                        + other.getDocTitle() + " says " + otherNumbers.get(0));
            }
        }
        return conflicts;
    }

    private String withSynonyms(List<String> keywords) {
        List<String> words = new ArrayList<>();
        for (String keyword : keywords) {
            words.add(SYNONYMS.getOrDefault(keyword, keyword));
        }
        return String.join(" ", words);
    }

    private void failIfAsked(String question) {
        if (question.contains(FAIL_MARKER)) {
            throw new LlmException("mock failure requested");
        }
    }
}
