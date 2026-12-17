package com.ai.docsearch.service;

import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.Document;
import com.ai.docsearch.repository.DocumentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DocumentService {

    @Autowired
    ApiClientService apiClientService;

    @Autowired
    DocumentRepository documentRepository;

    public Document getDocumentById(Long id) {
        return documentRepository.findById(id).orElse(null);
    }

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    public List<String> getAllTitles() {
        return documentRepository.findAll().stream().map(Document::getTitle).toList();
    }

    public List<Document> getAllowedDocuments(ApiClient client) {
        return documentRepository.findAll().stream().filter(document -> apiClientService.canRead(client, document)).toList();
    }

    public Document saveOrUpdate(String title, String content) {
        Document document = documentRepository.findByTitle(title);
        if (document == null) {
            document = new Document();
            document.setTitle(title);
        }
        document.setContent(content);
        document.setLoadedAt(LocalDateTime.now());
        return documentRepository.save(document);
    }
}