package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.model.TransactionStatus;

/** riskScore is null when the model could not be used. details is JSON. */
public record FraudDecision(TransactionStatus status, Double riskScore, String source,
                            String reason, String details) {
}
