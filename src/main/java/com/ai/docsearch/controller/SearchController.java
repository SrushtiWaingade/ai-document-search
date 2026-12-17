package com.ai.docsearch.controller;

import com.ai.docsearch.dto.SearchRequestDTO;
import com.ai.docsearch.executor.SearchExecutor;
import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.utils.IConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
public class SearchController implements IConstant {

    @Autowired
    SearchExecutor searchExecutor;

    @RequestMapping(value = "/ask", method = RequestMethod.POST, consumes = APPLICATION_JSON, produces = APPLICATION_JSON)
    public HttpEntity<?> ask(@RequestBody SearchRequestDTO request, @RequestAttribute(API_CLIENT_ATTRIBUTE) ApiClient client) {
        return searchExecutor.ask(request, client);
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.GET, produces = APPLICATION_JSON)
    public HttpEntity<?> getSearch(@PathVariable Long id, @RequestAttribute(API_CLIENT_ATTRIBUTE) ApiClient client) {
        return searchExecutor.getSearch(id, client);
    }

    @RequestMapping(value = "/{id}/trace", method = RequestMethod.GET, produces = APPLICATION_JSON)
    public HttpEntity<?> getTrace(@PathVariable Long id, @RequestAttribute(API_CLIENT_ATTRIBUTE) ApiClient client) {
        return searchExecutor.getTrace(id, client);
    }
}