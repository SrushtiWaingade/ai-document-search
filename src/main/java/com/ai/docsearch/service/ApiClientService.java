package com.ai.docsearch.service;

import com.ai.docsearch.config.AppProperties;
import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

@Component
public class ApiClientService {

    @Autowired
    AppProperties appProperties;

    public ApiClient findByKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            return null;
        }
        byte[] given = apiKey.getBytes(StandardCharsets.UTF_8);
        for (ApiClient client : appProperties.getClients()) {
            // constant time compare
            if (MessageDigest.isEqual(client.getApiKey().getBytes(StandardCharsets.UTF_8), given)) {
                return client;
            }
        }
        return null;
    }

    public boolean canRead(ApiClient client, Document document) {
        if (client.getDocuments() == null) {
            return false;
        }
        return Arrays.stream(client.getDocuments().split(","))
                .map(String::trim)
                .anyMatch(title -> title.equals(document.getTitle()));
    }
}