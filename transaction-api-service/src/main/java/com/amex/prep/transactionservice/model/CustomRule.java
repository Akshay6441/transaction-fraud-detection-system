package com.amex.prep.transactionservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "custom_rules")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    /** JSON array of conditions; all must match. */
    @Column(nullable = false, columnDefinition = "text")
    private String conditions;

    @Column(nullable = false, length = 10)
    private String action;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false, length = 50)
    private String createdBy;

    @Column(nullable = false)
    private Instant createdAt;
}
