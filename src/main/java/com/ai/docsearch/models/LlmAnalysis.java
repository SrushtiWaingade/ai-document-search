package com.ai.docsearch.models;

import lombok.Data;

import java.util.List;

/**
 * What the LLM concludes from the snippets of one round.
 */
@Data
public class LlmAnalysis {

    private boolean answerable;

    private String conclusion;

    private List<Evidence> evidence;

    private List<String> conflicts;

    private List<String> missingInfo;

    private String nextAction;

    private String reasoning;

    // New queries to try in the next round when the evidence is not enough
    private List<String> followUpQueries;
}