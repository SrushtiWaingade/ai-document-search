package com.ai.docsearch.executor;

import com.ai.docsearch.dto.DocumentSummaryDTO;
import com.ai.docsearch.models.Document;
import com.ai.docsearch.models.ErrorResponse;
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

    public HttpEntity<?> getAllDocuments() {
        List<DocumentSummaryDTO> documents = documentService.getAllDocuments().stream()
                .map(doc -> new DocumentSummaryDTO(doc.getId(), doc.getTitle(), doc.getLoadedAt()))
                .toList();
        return new ResponseEntity<>(documents, HttpStatus.OK);
    }

    public HttpEntity<?> getDocumentById(Long id) {
        Document document = documentService.getDocumentById(id);
        if (document == null) {
            return new ResponseEntity<>(new ErrorResponse(DOCUMENT_NOT_FOUND, HttpStatus.NOT_FOUND),
                    HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(document, HttpStatus.OK);
    }
}