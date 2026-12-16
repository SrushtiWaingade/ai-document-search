package com.ai.docsearch.utils;

public interface IConstant {

    String APPLICATION_JSON = "application/json";
    String DOCUMENT_NOT_FOUND = "Document Not found";
    int MAX_SNIPPET_LENGTH = 300;

    // LLM
    String LLM_PROVIDER_CLAUDE = "claude";
    long LLM_MAX_TOKENS = 16000;
    int MAX_LLM_TRIES = 2;
}