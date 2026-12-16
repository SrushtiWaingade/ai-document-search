package com.ai.docsearch.controller;

import com.ai.docsearch.executor.DocumentExecutor;
import com.ai.docsearch.utils.IConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController implements IConstant {

    @Autowired
    DocumentExecutor documentExecutor;

    @RequestMapping(value = "/list", method = RequestMethod.GET, produces = APPLICATION_JSON)
    public HttpEntity<?> getAllDocuments() {
        return documentExecutor.getAllDocuments();
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.GET, produces = APPLICATION_JSON)
    public HttpEntity<?> getDocumentById(@PathVariable Long id) {
        return documentExecutor.getDocumentById(id);
    }
}