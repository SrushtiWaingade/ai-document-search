package com.ai.docsearch.config;

import com.ai.docsearch.models.ApiClient;
import com.ai.docsearch.models.ErrorResponse;
import com.ai.docsearch.service.ApiClientService;
import com.ai.docsearch.utils.IConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class ApiKeyFilter extends OncePerRequestFilter implements IConstant {

    @Autowired
    ApiClientService apiClientService;

    ObjectMapper mapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ApiClient client = apiClientService.findByKey(request.getHeader(HEADER_API_KEY));
        if (client == null) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(APPLICATION_JSON);
            response.getWriter().write(mapper.writeValueAsString(new ErrorResponse(UNAUTHORIZED, HttpStatus.UNAUTHORIZED)));
            return;
        }
        request.setAttribute(API_CLIENT_ATTRIBUTE, client);
        chain.doFilter(request, response);
    }
}