package com.amex.prep.transactionservice.kafka;

import com.amex.prep.transactionservice.dto.TransactionEvent;
import com.amex.prep.transactionservice.model.OutboxEvent;
import com.amex.prep.transactionservice.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Sends saved events to Kafka. Delivery is at-least-once: the consumer must
 * tolerate duplicates.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final TransactionProducer transactionProducer;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${app.outbox.delay-ms:1000}")
    public void publishPending() {
        for (OutboxEvent outbox : outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                transactionProducer.publish(objectMapper.readValue(outbox.getPayload(), TransactionEvent.class));
                outbox.setPublishedAt(Instant.now());
                outboxEventRepository.save(outbox);
            } catch (Exception e) {
                log.error("Could not publish event for transaction [{}]; will retry",
                        outbox.getTransactionId(), e);
                return;
            }
        }
    }
}
