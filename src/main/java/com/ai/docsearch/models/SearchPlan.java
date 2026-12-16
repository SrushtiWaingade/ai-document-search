package com.ai.docsearch.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SearchPlan {

    // Empty when the question is clear
    private String clarifyingQuestion;

    private List<String> queries;
}