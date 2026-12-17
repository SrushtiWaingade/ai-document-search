package com.ai.docsearch.service;

import com.ai.docsearch.dto.SearchRequestDTO;
import com.ai.docsearch.dto.SearchResponseDTO;
import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.Document;
import com.ai.docsearch.models.Enums.SEARCH_STATUS;
import com.ai.docsearch.models.Enums.TRACE_ACTION;
import com.ai.docsearch.models.Evidence;
import com.ai.docsearch.models.LlmAnalysis;
import com.ai.docsearch.models.Search;
import com.ai.docsearch.models.SearchPlan;
import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.repository.SearchRepository;
import com.ai.docsearch.service.llm.LlmException;
import com.ai.docsearch.service.llm.LlmRetryService;
import com.ai.docsearch.utils.IConstant;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class SearchAgent implements IConstant {

    @Autowired
    RetrievalService retrievalService;

    @Autowired
    LlmRetryService llmRetryService;

    @Autowired
    TraceService traceService;

    @Autowired
    DocumentService documentService;

    @Autowired
    SearchRepository searchRepository;

    @Value("${search.max-rounds}")
    int maxRounds;

    ObjectMapper mapper = new ObjectMapper();

    public SearchResponseDTO search(SearchRequestDTO request, ApiClient client) {
        Search search = new Search();
        search.setQuestion(request.getQuestion());
        search.setClientName(client.getName());
        search.setLlmProvider(llmRetryService.getProviderName());
        search.setCreatedAt(LocalDateTime.now());
        search = searchRepository.save(search);
        Long searchId = search.getId();

        TRACE_ACTION step = TRACE_ACTION.VALIDATE;
        LlmAnalysis analysis = null;
        List<Evidence> evidence = new ArrayList<>();
        int round = 0;
        try {
            List<Document> allowed = documentService.getAllowedDocuments(client);
            List<Long> documentIds = request.getDocumentIds();
            if (documentIds == null) {
                documentIds = allowed.stream().map(Document::getId).toList();
            }
            int hidden = documentService.getAllDocuments().size() - allowed.size();
            traceService.log(searchId, step, "question has " + request.getQuestion().length() + " characters, "
                    + hidden + " documents not accessible to client " + client.getName());

            step = TRACE_ACTION.PLAN;
            List<String> titles = allowed.stream().map(Document::getTitle).toList();
            SearchPlan plan = llmRetryService.plan(searchId, request.getQuestion(), titles);
            if (plan.getClarifyingQuestion() != null && !plan.getClarifyingQuestion().isBlank()) {
                traceService.log(searchId, step, "asking user: " + plan.getClarifyingQuestion());
                search.setClarifyingQuestion(plan.getClarifyingQuestion());
                return finish(search, SEARCH_STATUS.NEEDS_CLARIFICATION, null, evidence, round);
            }
            traceService.log(searchId, step, "queries: " + plan.getQueries());

            List<String> queries = plan.getQueries();
            Set<String> triedQueries = new HashSet<>();
            List<Snippet> snippets = new ArrayList<>();
            while (true) {
                round++;
                for (String query : queries) {
                    triedQueries.add(query.toLowerCase().trim());
                }

                step = TRACE_ACTION.RETRIEVE;
                int newSnippets = 0;
                for (Snippet snippet : retrievalService.retrieve(queries, documentIds)) {
                    if (!snippets.contains(snippet)) {
                        snippets.add(snippet);
                        newSnippets++;
                    }
                }
                traceService.log(searchId, step, "round " + round + ": " + newSnippets + " new snippets for " + queries);
                if (newSnippets == 0) {
                    break;
                }

                step = TRACE_ACTION.ANALYZE;
                analysis = llmRetryService.analyze(searchId, request.getQuestion(), snippets);
                traceService.log(searchId, step, "round " + round + ", answerable: " + analysis.isAnswerable()
                        + ", provider: " + search.getLlmProvider() + ", reasoning: " + analysis.getReasoning());

                step = TRACE_ACTION.VERIFY_EVIDENCE;
                evidence = verifiedEvidence(analysis.getEvidence(), snippets);
                int dropped = analysis.getEvidence().size() - evidence.size();
                traceService.log(searchId, step, "kept " + evidence.size() + ", dropped " + dropped + " unverified quotes");

                if (analysis.isAnswerable() && !evidence.isEmpty()) {
                    traceService.log(searchId, TRACE_ACTION.CONCLUDE, analysis.getConclusion());
                    return finish(search, SEARCH_STATUS.ANSWERED, analysis, evidence, round);
                }

                List<String> nextQueries = newQueries(analysis.getFollowUpQueries(), triedQueries);
                if (round >= maxRounds || nextQueries.isEmpty()) {
                    break;
                }
                traceService.log(searchId, TRACE_ACTION.REFINE, "trying " + nextQueries);
                queries = nextQueries;
            }

            traceService.log(searchId, TRACE_ACTION.CONCLUDE, "not enough information after " + round + " rounds");
            return finish(search, SEARCH_STATUS.INSUFFICIENT_INFO, analysis, evidence, round);
        } catch (LlmException e) {
            // already traced by LlmRetryService
            return failed(search, round);
        } catch (Exception e) {
            traceService.log(searchId, TRACE_ACTION.ERROR, step + " failed: " + e.getMessage());
            return failed(search, round);
        }
    }

    private List<Evidence> verifiedEvidence(List<Evidence> evidence, List<Snippet> snippets) {
        List<Evidence> verified = new ArrayList<>();
        for (Evidence item : evidence) {
            if (item.getQuote() == null || item.getQuote().isBlank()) {
                continue;
            }
            String quote = normalize(item.getQuote());
            for (Snippet snippet : snippets) {
                if (snippet.getDocId().equals(item.getDocId()) && normalize(snippet.getText()).contains(quote)) {
                    verified.add(item);
                    break;
                }
            }
        }
        return verified;
    }

    private String normalize(String text) {
        return text.toLowerCase().replaceAll("\\s+", " ").trim();
    }

    private List<String> newQueries(List<String> followUpQueries, Set<String> triedQueries) {
        List<String> queries = new ArrayList<>();
        if (followUpQueries == null) {
            return queries;
        }
        for (String query : followUpQueries) {
            if (query != null && !query.isBlank() && !triedQueries.contains(query.toLowerCase().trim())) {
                queries.add(query);
            }
        }
        return queries;
    }
    private SearchResponseDTO failed(Search search, int round) {
        search.setConclusion(SEARCH_FAILED);
        search.setNextAction("Try again later");
        return finish(search, SEARCH_STATUS.FAILED, null, new ArrayList<>(), round);
    }

    private SearchResponseDTO finish(Search search, SEARCH_STATUS status, LlmAnalysis analysis,
                                     List<Evidence> evidence, int round) {
        List<String> conflicts = new ArrayList<>();
        List<String> missingInfo = new ArrayList<>();
        if (analysis != null) {
            search.setConclusion(analysis.getConclusion());
            search.setNextAction(analysis.getNextAction());
            if (status == SEARCH_STATUS.INSUFFICIENT_INFO && analysis.isAnswerable()) {
                // answer not backed by quotes
                search.setConclusion(UNVERIFIED_ANSWER);
            }
            if (analysis.getConflicts() != null) {
                conflicts = analysis.getConflicts();
            }
            if (analysis.getMissingInfo() != null) {
                missingInfo = analysis.getMissingInfo();
            }
        } else if (status == SEARCH_STATUS.INSUFFICIENT_INFO) {
            search.setConclusion(NOTHING_FOUND);
            search.setNextAction(NOTHING_FOUND_NEXT_ACTION);
        }

        search.setStatus(status);
        search.setRounds(round);
        search.setEvidence(toJson(evidence));
        search.setConflicts(toJson(conflicts));
        search.setMissingInfo(toJson(missingInfo));
        searchRepository.save(search);

        SearchResponseDTO response = new SearchResponseDTO();
        response.setSearchId(search.getId());
        response.setStatus(status);
        response.setLlmProvider(search.getLlmProvider());
        response.setConclusion(search.getConclusion());
        response.setClarifyingQuestion(search.getClarifyingQuestion());
        response.setEvidence(evidence);
        response.setConflicts(conflicts);
        response.setMissingInfo(missingInfo);
        response.setNextAction(search.getNextAction());
        response.setRounds(round);
        return response;
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}