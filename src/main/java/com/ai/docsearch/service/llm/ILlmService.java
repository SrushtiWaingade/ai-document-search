package com.ai.docsearch.service.llm;

import com.ai.docsearch.models.LlmAnalysis;
import com.ai.docsearch.models.SearchPlan;
import com.ai.docsearch.models.Snippet;

import java.util.List;

/**
 * The LLM contract. Real: LlmService. Mock: MockLlmServiceImpl (step 10).
 * Only LlmRetryService calls it.
 */
public interface ILlmService {

    String getProviderName();

    SearchPlan plan(String question, List<String> docTitles);

    LlmAnalysis analyze(String question, List<Snippet> snippets);
}