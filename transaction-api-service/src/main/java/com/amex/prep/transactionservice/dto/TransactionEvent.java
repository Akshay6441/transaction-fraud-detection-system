package com.amex.prep.transactionservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Lightweight event payload published to Kafka when a transaction is created.
 * Kept separate from the JPA entity so the wire format can evolve independently
 * of the persistence model.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionEvent {
    private String transactionId;
    private String cardHolderName;
    private String merchantName;
    private BigDecimal amount;
    private String currency;
    private Instant createdAt;
    private String customerId;
    private String merchantCategory;
    private String deviceId;
    private String country;
    private String email;
    private String phone;
    private String ipAddress;
}
