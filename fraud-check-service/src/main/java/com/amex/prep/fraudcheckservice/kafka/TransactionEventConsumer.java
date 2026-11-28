package com.amex.prep.fraudcheckservice.kafka;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionRecord;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.TransactionRecordRepository;
import com.amex.prep.fraudcheckservice.service.FraudCheckService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {

    private final TransactionRecordRepository transactionRecordRepository;
    private final FraudCheckService fraudCheckService;

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(TransactionEvent event) {
        log.info("Received transaction event [{}] for fraud check", event.getTransactionId());

        TransactionStatus decision = fraudCheckService.evaluate(event);

        transactionRecordRepository.findById(event.getTransactionId()).ifPresentOrElse(
                record -> {
                    // Kafka can redeliver an event; never overwrite an earlier decision.
                    if (record.getStatus() != TransactionStatus.PENDING) {
                        log.info("Transaction [{}] is already {}, skipping",
                                event.getTransactionId(), record.getStatus());
                        return;
                    }
                    record.setStatus(decision);
                    record.setReviewedAt(Instant.now());
                    transactionRecordRepository.save(record);
                    log.info("Transaction [{}] marked as {}", event.getTransactionId(), decision);
                },
                () -> log.warn("Transaction [{}] not found in shared DB when applying fraud decision",
                        event.getTransactionId())
        );
    }
}
