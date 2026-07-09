package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class FraudCheckServiceTest {

    @Test
    void evaluate_flagsHighAmountTransactions() {
        FraudCheckService service = new FraudCheckService();
        ReflectionTestUtils.setField(service, "highAmountThreshold", new BigDecimal("50000"));

        TransactionEvent event = new TransactionEvent(
                "txn-1", "Akshay", "Diwali Bazaar", new BigDecimal("75000"), "INR", Instant.now());

        assertThat(service.evaluate(event)).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
    }

    @Test
    void evaluate_approvesNormalAmountTransactions() {
        FraudCheckService service = new FraudCheckService();
        ReflectionTestUtils.setField(service, "highAmountThreshold", new BigDecimal("50000"));

        TransactionEvent event = new TransactionEvent(
                "txn-2", "Akshay", "Diwali Bazaar", new BigDecimal("2500"), "INR", Instant.now());

        assertThat(service.evaluate(event)).isEqualTo(TransactionStatus.APPROVED);
    }
}
