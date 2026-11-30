package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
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

    // Read-only context used to compare a payment with the customer's history.
    @Column(insertable = false, updatable = false)
    private String customerId;

    @Column(insertable = false, updatable = false)
    private String deviceId;

    @Column(insertable = false, updatable = false)
    private String email;

    @Column(insertable = false, updatable = false)
    private String phone;

    @Column(insertable = false, updatable = false)
    private String ipAddress;

    @Column(insertable = false, updatable = false)
    private BigDecimal amount;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @Column(columnDefinition = "text")
    private String decisionDetails;

    private Double riskScore;

    private String decisionSource;

    private String decisionReason;

    private Instant scoredAt;
}
