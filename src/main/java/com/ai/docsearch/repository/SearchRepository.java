package com.ai.docsearch.repository;

import com.ai.docsearch.models.Search;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SearchRepository extends JpaRepository<Search, Long> {
}