package com.amex.prep.transactionservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String cardHolderName;

    @Column(nullable = false)
    private String merchantName;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant reviewedAt;

    private String createdBy;

    private String customerId;

    private String merchantCategory;

    private String deviceId;

    private String country;

    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 45)
    private String ipAddress;

    /** Username of the person working on this case. */
    @Column(length = 50)
    private String assignedTo;

    /** JSON describing triggered rules and model factors. */
    @Column(columnDefinition = "text")
    private String decisionDetails;

    /** Model fraud probability; null when only the rule was applied. */
    private Double riskScore;

    private String decisionSource;

    private String decisionReason;

    private Instant scoredAt;

    private String reviewedBy;

    @Column(length = 500)
    private String reviewNote;
}
