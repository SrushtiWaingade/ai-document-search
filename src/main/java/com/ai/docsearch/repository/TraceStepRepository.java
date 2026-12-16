package com.ai.docsearch.repository;

import com.ai.docsearch.models.TraceStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TraceStepRepository extends JpaRepository<TraceStep, Long> {

    List<TraceStep> findBySearchIdOrderByStepNoAsc(Long searchId);

    long countBySearchId(Long searchId);
}