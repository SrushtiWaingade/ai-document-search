package com.ai.docsearch.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Evidence {

    private Long docId;

    private String docTitle;

    // Copied word for word from a snippet
    private String quote;
}