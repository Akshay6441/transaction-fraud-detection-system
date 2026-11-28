package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Deliberately maps only the columns this service needs to read/update
 * (id, status and scoring results) on the shared "transactions" table. It does NOT
 * own the full transaction schema — that belongs to transaction-api-service.
 * This keeps the coupling to "just enough to do the fraud-check job."
 */
@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
public class TransactionRecord {

    @Id
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    private Double riskScore;

    private String decisionSource;

    private String decisionReason;

    private Instant scoredAt;
}
