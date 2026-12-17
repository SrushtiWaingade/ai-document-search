package com.ai.docsearch.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "searches")
public class Search {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String question;

    @Enumerated(EnumType.STRING)
    private Enums.SEARCH_STATUS status;

    private String llmProvider;

    @Lob
    private String conclusion;

    @Column(length = 1000)
    private String clarifyingQuestion;

    // stored as json
    @Lob
    private String evidence;

    @Lob
    private String conflicts;

    @Lob
    private String missingInfo;

    @Column(length = 1000)
    private String nextAction;

    private int rounds;

    private String clientName;

    private LocalDateTime createdAt;
}