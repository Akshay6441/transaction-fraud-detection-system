package com.amex.prep.transactionservice.kafka;

import com.amex.prep.transactionservice.dto.TransactionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionProducer {

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    @Value("${app.kafka.topic}")
    private String topic;

    public void publish(TransactionEvent event) {
        log.info("Publishing transaction event [{}] to topic [{}]", event.getTransactionId(), topic);
        kafkaTemplate.send(topic, event.getTransactionId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish transaction event [{}]; it will stay PENDING",
                                event.getTransactionId(), ex);
                    }
                });
    }
}
