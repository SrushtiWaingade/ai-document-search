package com.ai.docsearch.utils;

public interface IConstant {

    String APPLICATION_JSON = "application/json";
    String HEADER_API_KEY = "X-API-Key";
    String API_CLIENT_ATTRIBUTE = "apiClient";

    int MAX_SNIPPET_LENGTH = 300;
    int MAX_QUESTION_LENGTH = 500;

    String LLM_PROVIDER_CLAUDE = "claude";
    String LLM_PROVIDER_MOCK = "mock";
    long LLM_MAX_TOKENS = 16000;
    int MAX_LLM_TRIES = 2;

    String DOCUMENT_NOT_FOUND = "Document not found";
    String SEARCH_NOT_FOUND = "Search not found";
    String INVALID_QUESTION = "Question is required";
    String QUESTION_TOO_LONG = "Question must be at most 500 characters";
    String UNKNOWN_DOCUMENT = "One or more documentIds do not exist";
    String UNAUTHORIZED = "Missing or invalid API key";
    String ACCESS_DENIED = "You do not have access to this document";
    String INTERNAL_ERROR = "Something went wrong, please try again";

    String SEARCH_FAILED = "Search could not be completed safely";
    String NOTHING_FOUND = "No relevant information was found in the documents";
    String UNVERIFIED_ANSWER = "An answer was found but it could not be backed by quotes from the documents";
    String NOTHING_FOUND_NEXT_ACTION = "Rephrase the question or add a document that covers this topic";
}