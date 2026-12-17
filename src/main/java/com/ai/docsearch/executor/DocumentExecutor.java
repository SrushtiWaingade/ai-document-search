package com.ai.docsearch.executor;

import com.ai.docsearch.dto.DocumentSummaryDTO;
import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.Document;
import com.ai.docsearch.models.ErrorResponse;
import com.ai.docsearch.service.ApiClientService;
import com.ai.docsearch.service.DocumentService;
import com.ai.docsearch.utils.IConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DocumentExecutor implements IConstant {

    @Autowired
    DocumentService documentService;

    @Autowired
    ApiClientService apiClientService;

    public HttpEntity<?> getAllDocuments(ApiClient client) {
        List<DocumentSummaryDTO> documents = documentService.getAllowedDocuments(client).stream()
                .map(doc -> new DocumentSummaryDTO(doc.getId(), doc.getTitle(), doc.getLoadedAt()))
                .toList();
        return new ResponseEntity<>(documents, HttpStatus.OK);
    }

    public HttpEntity<?> getDocumentById(Long id, ApiClient client) {
        Document document = documentService.getDocumentById(id);
        if (document == null) {
            return new ResponseEntity<>(new ErrorResponse(DOCUMENT_NOT_FOUND, HttpStatus.NOT_FOUND),
                    HttpStatus.NOT_FOUND);
        }
        if (!apiClientService.canRead(client, document)) {
            return new ResponseEntity<>(new ErrorResponse(ACCESS_DENIED, HttpStatus.FORBIDDEN), HttpStatus.FORBIDDEN);
        }
        return new ResponseEntity<>(document, HttpStatus.OK);
    }
}