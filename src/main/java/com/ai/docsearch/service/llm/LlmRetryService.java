package com.ai.docsearch.service.llm;

import com.ai.docsearch.models.Enums.TRACE_ACTION;
import com.ai.docsearch.models.LlmAnalysis;
import com.ai.docsearch.models.SearchPlan;
import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.service.TraceService;
import com.ai.docsearch.utils.IConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import java.util.function.Supplier;

@Component
public class LlmRetryService implements IConstant {

    @Autowired
    ILlmService llmService;

    @Autowired
    TraceService traceService;

    @Value("${llm.timeout-ms}")
    long timeoutMs;

    public String getProviderName() {
        return llmService.getProviderName();
    }

    public SearchPlan plan(Long searchId, String question, List<String> docTitles) {
        return callWithRetry(searchId, () -> llmService.plan(question, docTitles), this::isValidPlan);
    }

    public LlmAnalysis analyze(Long searchId, String question, List<Snippet> snippets) {
        return callWithRetry(searchId, () -> llmService.analyze(question, snippets), this::isValidAnalysis);
    }

    private <T> T callWithRetry(Long searchId, Supplier<T> llmCall, Predicate<T> isValid) {
        String lastError = null;
        for (int tryNo = 1; tryNo <= MAX_LLM_TRIES; tryNo++) {
            CompletableFuture<T> future = CompletableFuture.supplyAsync(llmCall);
            try {
                T result = future.get(timeoutMs, TimeUnit.MILLISECONDS);
                if (isValid.test(result)) {
                    return result;
                }
                lastError = "LLM returned invalid output";
            } catch (TimeoutException e) {
                future.cancel(true);
                lastError = "LLM call timed out after " + timeoutMs + " ms";
            } catch (ExecutionException e) {
                lastError = e.getCause().getMessage();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                lastError = "LLM call interrupted";
            }

            if (tryNo < MAX_LLM_TRIES) {
                traceService.log(searchId, TRACE_ACTION.LLM_RETRY, "Try " + tryNo + " failed: " + lastError);
            }
        }
        traceService.log(searchId, TRACE_ACTION.ERROR, "LLM failed after " + MAX_LLM_TRIES + " tries: " + lastError);
        throw new LlmException(lastError);
    }

    private boolean isValidPlan(SearchPlan plan) {
        if (plan == null) {
            return false;
        }
        boolean hasQuestion = plan.getClarifyingQuestion() != null && !plan.getClarifyingQuestion().isBlank();
        boolean hasQueries = plan.getQueries() != null && !plan.getQueries().isEmpty();
        return hasQuestion || hasQueries;
    }

    private boolean isValidAnalysis(LlmAnalysis analysis) {
        return analysis != null && analysis.getConclusion() != null && analysis.getEvidence() != null;
    }
}
