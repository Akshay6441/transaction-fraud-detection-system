package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Simple rule-based fraud check. In a real system this would call out to a
 * scoring model or rules engine; here it demonstrates the pattern: consume
 * an event, apply business logic, return a decision.
 */
@Service
public class FraudCheckService {

    @Value("${app.fraud.high-amount-threshold}")
    private BigDecimal highAmountThreshold;

    public TransactionStatus evaluate(TransactionEvent event) {
        if (event.getAmount().compareTo(highAmountThreshold) > 0) {
            return TransactionStatus.FLAGGED_FOR_REVIEW;
        }
        return TransactionStatus.APPROVED;
    }
}
