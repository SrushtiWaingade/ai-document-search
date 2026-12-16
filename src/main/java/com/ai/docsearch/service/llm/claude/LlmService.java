// REAL LLM — calls Anthropic API
package com.ai.docsearch.service.llm.claude;

import com.ai.docsearch.models.LlmAnalysis;
import com.ai.docsearch.models.SearchPlan;
import com.ai.docsearch.models.Snippet;
import com.ai.docsearch.service.llm.ILlmService;
import com.ai.docsearch.service.llm.LlmException;
import com.ai.docsearch.utils.IConstant;
import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredTextBlock;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * REAL LLM. Calls Claude through the official Anthropic Java SDK.
 * Needs ANTHROPIC_API_KEY (or `ant auth login`) when the app runs. Tests never call the real API.
 */
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "claude")
public class LlmService implements ILlmService, IConstant {

    @Value("${llm.model}")
    String model;

    @Value("${llm.timeout-ms}")
    long timeoutMs;

    AnthropicClient client;

    @PostConstruct
    void init() {
        // Retries are done by LlmRetryService, so the SDK must not retry on its own
        client = AnthropicOkHttpClient.builder()
                .fromEnv()
                .maxRetries(0)
                .timeout(Duration.ofMillis(timeoutMs))
                .build();
    }

    @Override
    public String getProviderName() {
        return LLM_PROVIDER_CLAUDE;
    }

    @Override
    public SearchPlan plan(String question, List<String> docTitles) {
        String userMessage = "<question>" + question + "</question>\n"
                + "<document_titles>\n" + String.join("\n", docTitles) + "\n</document_titles>";
        return call(readPrompt("prompts/plan.txt"), userMessage, SearchPlan.class);
    }

    @Override
    public LlmAnalysis analyze(String question, List<Snippet> snippets) {
        StringBuilder documents = new StringBuilder("<documents>\n");
        for (Snippet snippet : snippets) {
            documents.append("<snippet docId=\"").append(snippet.getDocId())
                    .append("\" docTitle=\"").append(snippet.getDocTitle()).append("\">")
                    .append(snippet.getText())
                    .append("</snippet>\n");
        }
        documents.append("</documents>");

        String userMessage = documents + "\n<question>" + question + "</question>";
        return call(readPrompt("prompts/analyze.txt"), userMessage, LlmAnalysis.class);
    }

    /**
     * Sends one request and returns the reply as a typed object (structured outputs: the API
     * returns JSON that matches the class, and the SDK converts it).
     */
    private <T> T call(String systemPrompt, String userMessage, Class<T> outputClass) {
        StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(LLM_MAX_TOKENS)
                .outputConfig(outputClass)
                .system(systemPrompt)
                .addUserMessage(userMessage)
                .build();

        try {
            StructuredMessage<T> message = client.messages().create(params);
            if (message.stopReason().isPresent() && message.stopReason().get().equals(StopReason.REFUSAL)) {
                throw new LlmException("Claude refused to answer");
            }
            return message.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(StructuredTextBlock::text)
                    .findFirst()
                    .orElseThrow(() -> new LlmException("Claude returned no text"));
        } catch (AnthropicException e) {
            throw new LlmException("Claude call failed: " + e.getMessage(), e);
        }
    }

    private String readPrompt(String path) {
        try {
            return new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new LlmException("Prompt file missing: " + path, e);
        }
    }
}