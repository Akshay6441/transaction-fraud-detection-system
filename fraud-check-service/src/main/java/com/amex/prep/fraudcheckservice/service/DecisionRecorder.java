package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.Alert;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.AlertRepository;
import com.amex.prep.fraudcheckservice.repository.TransactionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Saves a decision and its alert together. */
@Service
@RequiredArgsConstructor
@Slf4j
public class DecisionRecorder {

    private final TransactionRecordRepository transactions;
    private final AlertRepository alerts;

    @Transactional
    public void record(TransactionEvent event, FraudDecision decision) {
        int updated = transactions.applyDecision(event.getTransactionId(), TransactionStatus.PENDING,
                decision.status(), decision.riskScore(), decision.source(), decision.reason(),
                decision.details(), Instant.now());
        if (updated == 0) {
            // Redelivered event, instant decision already made, or unknown payment.
            log.info("Transaction [{}] is not pending, skipping", event.getTransactionId());
            return;
        }
        log.info("Transaction [{}] marked as {}", event.getTransactionId(), decision.status());
        if (decision.status() == TransactionStatus.APPROVED) {
            return;
        }
        boolean high = decision.status() == TransactionStatus.REJECTED
                || decision.riskScore() != null && decision.riskScore() >= 0.5
                || decision.reason().contains("Sanctions screening");
        String message = "INR " + event.getAmount().toPlainString() + " at "
                + event.getMerchantName() + ". " + decision.reason();
        alerts.save(new Alert(null, event.getTransactionId(), high ? "HIGH" : "MEDIUM",
                message.length() > 500 ? message.substring(0, 500) : message, Instant.now()));
    }
}
