package com.amex.prep.fraudcheckservice.kafka;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionRecord;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.TransactionRecordRepository;
import com.amex.prep.fraudcheckservice.service.FraudCheckService;
import com.amex.prep.fraudcheckservice.service.FraudDecision;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionEventConsumerTest {

    @Mock
    private TransactionRecordRepository repository;

    @Mock
    private FraudCheckService fraudCheckService;

    @InjectMocks
    private TransactionEventConsumer consumer;

    private final TransactionEvent event = TransactionEvent.builder()
            .transactionId("txn-1")
            .amount(new BigDecimal("75000"))
            .createdAt(Instant.now())
            .build();

    private TransactionRecord recordWith(TransactionStatus status) {
        TransactionRecord record = new TransactionRecord();
        record.setId("txn-1");
        record.setStatus(status);
        when(repository.findById("txn-1")).thenReturn(Optional.of(record));
        when(fraudCheckService.evaluate(event)).thenReturn(
                new FraudDecision(TransactionStatus.FLAGGED_FOR_REVIEW, null, "RULES", "test", "{}"));
        return record;
    }

    @Test
    void consume_updatesPendingTransaction() {
        TransactionRecord record = recordWith(TransactionStatus.PENDING);

        consumer.consume(event);

        assertThat(record.getStatus()).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
        assertThat(record.getScoredAt()).isNotNull();
        verify(repository).save(record);
    }

    @Test
    void consume_doesNotOverwriteAnEarlierDecision() {
        TransactionRecord record = recordWith(TransactionStatus.REJECTED);

        consumer.consume(event);

        assertThat(record.getStatus()).isEqualTo(TransactionStatus.REJECTED);
        verify(repository, never()).save(any());
    }
}
