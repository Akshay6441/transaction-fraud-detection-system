package com.amex.prep.fraudcheckservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Must match the JSON shape published by transaction-api-service's
 * TransactionEvent. This is the "contract" between the two services —
 * in a real system this would be a shared schema (Avro/Protobuf via a
 * schema registry, or a shared client library) instead of duplicated DTOs.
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
