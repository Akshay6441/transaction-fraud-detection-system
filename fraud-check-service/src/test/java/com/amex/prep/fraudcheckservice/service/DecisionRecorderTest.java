package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.AlertRepository;
import com.amex.prep.fraudcheckservice.repository.TransactionRecordRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DecisionRecorderTest {

    private final TransactionRecordRepository transactions = mock(TransactionRecordRepository.class);
    private final AlertRepository alerts = mock(AlertRepository.class);
    private final DecisionRecorder recorder = new DecisionRecorder(transactions, alerts);

    private void record(int rowsUpdated, TransactionStatus status) {
        when(transactions.applyDecision(eq("txn-1"), eq(TransactionStatus.PENDING), eq(status),
                any(), any(), any(), any(), any())).thenReturn(rowsUpdated);
        recorder.record(TransactionEvent.builder().transactionId("txn-1").merchantName("Shop")
                        .amount(new BigDecimal("10")).build(),
                new FraudDecision(status, null, "RULES", "test", "{}"));
    }

    @Test
    void alertsOnceForAFlaggedPayment() {
        record(1, TransactionStatus.FLAGGED_FOR_REVIEW);
        verify(alerts).save(any());
    }

    @Test
    void doesNotAlertWhenAlreadyDecided() {
        record(0, TransactionStatus.FLAGGED_FOR_REVIEW);
        verify(alerts, never()).save(any());
    }

    @Test
    void doesNotAlertForAnApprovedPayment() {
        record(1, TransactionStatus.APPROVED);
        verify(alerts, never()).save(any());
    }
}
