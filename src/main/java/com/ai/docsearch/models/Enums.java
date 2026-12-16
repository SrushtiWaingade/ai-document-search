package com.ai.docsearch.models;

public class Enums {

    public enum SEARCH_STATUS {
        ANSWERED,
        NEEDS_CLARIFICATION,
        INSUFFICIENT_INFO,
        FAILED
    }

    public enum TRACE_ACTION {
        VALIDATE,
        CHECK_AMBIGUITY,
        RETRIEVE,
        ANALYZE,
        VERIFY_EVIDENCE,
        CONCLUDE,
        LLM_RETRY,
        ERROR
    }
}
