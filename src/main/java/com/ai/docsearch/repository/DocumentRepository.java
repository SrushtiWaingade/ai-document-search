package com.ai.docsearch.repository;

import com.ai.docsearch.models.Document;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    Document findByTitle(String title);
}