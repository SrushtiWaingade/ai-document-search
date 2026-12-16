package com.ai.docsearch.service;

import com.ai.docsearch.models.Enums;
import com.ai.docsearch.models.TraceStep;
import com.ai.docsearch.repository.TraceStepRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Records every step the search agent takes, so a search can be reviewed later.
 */
@Component
public class TraceService {

    @Autowired
    TraceStepRepository traceStepRepository;

    public TraceStep log(Long searchId, Enums.TRACE_ACTION action, String detail) {
        TraceStep step = new TraceStep();
        step.setSearchId(searchId);
        // One search runs its steps one after another, so count + 1 is safe here
        step.setStepNo((int) traceStepRepository.countBySearchId(searchId) + 1);
        step.setAction(action);
        step.setDetail(detail);
        step.setCreatedAt(LocalDateTime.now());
        return traceStepRepository.save(step);
    }

    public List<TraceStep> getTrace(Long searchId) {
        return traceStepRepository.findBySearchIdOrderByStepNoAsc(searchId);
    }
}