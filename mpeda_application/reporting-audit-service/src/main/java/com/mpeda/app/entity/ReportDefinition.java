package com.mpeda.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "report_definitions")
@Getter
@Setter
@NoArgsConstructor
public class ReportDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "report_code", nullable = false, length = 80)
    private String reportCode;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "query_definition", nullable = false, columnDefinition = "text")
    private String queryDefinition;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
