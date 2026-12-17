package com.ai.docsearch.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiClient {

    private String name;

    private String apiKey;

    // comma separated document titles
    private String documents;
}