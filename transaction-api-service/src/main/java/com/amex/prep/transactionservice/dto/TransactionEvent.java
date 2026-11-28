package com.amex.prep.transactionservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Lightweight event payload published to Kafka when a transaction is created.
 * Kept separate from the JPA entity so the wire format can evolve independently
 * of the persistence model.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEvent {
    private String transactionId;
    private String cardHolderName;
    private String merchantName;
    private BigDecimal amount;
    private String currency;
    private Instant createdAt;
    /** Optional model inputs (Time, V1-V28). */
    private Map<String, Double> features;
}
