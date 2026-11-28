package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.model.TransactionStatus;

/** riskScore is null when the model was not used. */
public record FraudDecision(TransactionStatus status, Double riskScore, String source, String reason) {
}
