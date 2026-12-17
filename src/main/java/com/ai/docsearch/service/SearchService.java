package com.ai.docsearch.service;

import com.ai.docsearch.dto.SearchResponseDTO;
import com.ai.docsearch.models.Evidence;
import com.ai.docsearch.models.Search;
import com.ai.docsearch.repository.SearchRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SearchService {

    @Autowired
    SearchRepository searchRepository;

    ObjectMapper mapper = new ObjectMapper();

    public SearchResponseDTO getSearch(Long id, String clientName) {
        Search search = searchRepository.findById(id).orElse(null);
        // other client's search looks same as missing one
        if (search == null || !clientName.equals(search.getClientName())) {
            return null;
        }

        SearchResponseDTO response = new SearchResponseDTO();
        response.setSearchId(search.getId());
        response.setStatus(search.getStatus());
        response.setLlmProvider(search.getLlmProvider());
        response.setConclusion(search.getConclusion());
        response.setClarifyingQuestion(search.getClarifyingQuestion());
        response.setEvidence(fromJson(search.getEvidence(), new TypeReference<List<Evidence>>() {}));
        response.setConflicts(fromJson(search.getConflicts(), new TypeReference<List<String>>() {}));
        response.setMissingInfo(fromJson(search.getMissingInfo(), new TypeReference<List<String>>() {}));
        response.setNextAction(search.getNextAction());
        response.setRounds(search.getRounds());
        return response;
    }

    private <T> List<T> fromJson(String json, TypeReference<List<T>> type) {
        if (json == null) {
            return new ArrayList<>();
        }
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }
}