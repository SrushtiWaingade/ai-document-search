package com.ai.docsearch.dto;

import com.ai.docsearch.models.Enums;
import com.ai.docsearch.models.Evidence;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SearchResponseDTO {

    private Long searchId;
    private Enums.SEARCH_STATUS status;
    private String llmProvider;
    private String conclusion;
    private String clarifyingQuestion;
    private List<Evidence> evidence;
    private List<String> conflicts;
    private List<String> missingInfo;
    private String nextAction;
    private int rounds;
}