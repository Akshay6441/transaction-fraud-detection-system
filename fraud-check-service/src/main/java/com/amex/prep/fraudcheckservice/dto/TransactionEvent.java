package com.amex.prep.fraudcheckservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Must match the JSON shape published by transaction-api-service's
 * TransactionEvent. This is the "contract" between the two services —
 * in a real system this would be a shared schema (Avro/Protobuf via a
 * schema registry, or a shared client library) instead of duplicated DTOs.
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
