package com.amex.prep.fraudcheckservice.kafka;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.service.DecisionRecorder;
import com.amex.prep.fraudcheckservice.service.FraudCheckService;
import com.amex.prep.fraudcheckservice.service.FraudDecision;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionEventConsumerTest {

    @Test
    void consume_recordsTheDecision() {
        FraudCheckService checks = mock(FraudCheckService.class);
        DecisionRecorder recorder = mock(DecisionRecorder.class);
        TransactionEvent event = TransactionEvent.builder().transactionId("txn-1").build();
        FraudDecision decision =
                new FraudDecision(TransactionStatus.APPROVED, null, "RULES", "test", "{}");
        when(checks.evaluate(event)).thenReturn(decision);

        new TransactionEventConsumer(checks, recorder).consume(event);

        verify(recorder).record(event, decision);
    }
}
