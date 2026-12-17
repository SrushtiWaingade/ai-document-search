package com.ai.docsearch.executor;

import com.ai.docsearch.dto.SearchRequestDTO;
import com.ai.docsearch.dto.SearchResponseDTO;
import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.Document;
import com.ai.docsearch.models.ErrorResponse;
import com.ai.docsearch.service.ApiClientService;
import com.ai.docsearch.service.DocumentService;
import com.ai.docsearch.service.SearchAgent;
import com.ai.docsearch.service.SearchService;
import com.ai.docsearch.service.TraceService;
import com.ai.docsearch.utils.IConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class SearchExecutor implements IConstant {

    @Autowired
    SearchAgent searchAgent;

    @Autowired
    SearchService searchService;

    @Autowired
    TraceService traceService;

    @Autowired
    DocumentService documentService;

    @Autowired
    ApiClientService apiClientService;

    public HttpEntity<?> ask(SearchRequestDTO request, ApiClient client) {
        String question = request.getQuestion();
        if (question == null || question.isBlank()) {
            return error(INVALID_QUESTION, HttpStatus.BAD_REQUEST);
        }
        if (question.length() > MAX_QUESTION_LENGTH) {
            return error(QUESTION_TOO_LONG, HttpStatus.BAD_REQUEST);
        }
        if (request.getDocumentIds() != null) {
            for (Long documentId : request.getDocumentIds()) {
                Document document = documentService.getDocumentById(documentId);
                if (document == null) {
                    return error(UNKNOWN_DOCUMENT, HttpStatus.BAD_REQUEST);
                }
                if (!apiClientService.canRead(client, document)) {
                    return error(ACCESS_DENIED, HttpStatus.FORBIDDEN);
                }
            }
        }

        try {
            request.setQuestion(question.trim());
            return new ResponseEntity<>(searchAgent.search(request, client), HttpStatus.OK);
        } catch (Exception e) {
            return error(INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public HttpEntity<?> getSearch(Long id, ApiClient client) {
        SearchResponseDTO search = searchService.getSearch(id, client.getName());
        if (search == null) {
            return error(SEARCH_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(search, HttpStatus.OK);
    }

    public HttpEntity<?> getTrace(Long id, ApiClient client) {
        if (searchService.getSearch(id, client.getName()) == null) {
            return error(SEARCH_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(traceService.getTrace(id), HttpStatus.OK);
    }

    private HttpEntity<?> error(String message, HttpStatus status) {
        return new ResponseEntity<>(new ErrorResponse(message, status), status);
    }
}