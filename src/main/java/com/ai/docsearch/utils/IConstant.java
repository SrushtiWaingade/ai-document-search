package com.ai.docsearch.utils;

public interface IConstant {

    String APPLICATION_JSON = "application/json";
    String DOCUMENT_NOT_FOUND = "Document Not found";
    int MAX_SNIPPET_LENGTH = 300;

    // LLM
    String LLM_PROVIDER_CLAUDE = "claude";
    long LLM_MAX_TOKENS = 16000;
    int MAX_LLM_TRIES = 2;

    String SEARCH_FAILED = "Search could not be completed safely";
    String NOTHING_FOUND = "No relevant information was found in the documents";
    String UNVERIFIED_ANSWER = "An answer was found but it could not be backed by quotes from the documents";
    String NOTHING_FOUND_NEXT_ACTION = "Rephrase the question or add a document that covers this topic";

}