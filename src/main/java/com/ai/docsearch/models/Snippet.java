package com.ai.docsearch.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One sentence found by Lucene. Not stored in the DB.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Snippet {

    private Long docId;

    private String docTitle;

    private String text;

    private float score;
}