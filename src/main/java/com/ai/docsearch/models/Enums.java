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
        PLAN,
        RETRIEVE,
        ANALYZE,
        VERIFY_EVIDENCE,
        REFINE,
        CONCLUDE,
        LLM_RETRY,
        ERROR
    }
}