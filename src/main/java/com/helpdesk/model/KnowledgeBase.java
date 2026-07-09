package com.helpdesk.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "knowledge_base")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "problem_keyword", nullable = false, unique = true)
    private String problemKeyword;

    @NotBlank
    @Lob
    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String solution;

    @NotBlank
    @Column(nullable = false)
    private String category;
}
