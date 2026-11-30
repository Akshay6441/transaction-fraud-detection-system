package com.amex.prep.fraudcheckservice.kafka;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.service.DecisionRecorder;
import com.amex.prep.fraudcheckservice.service.FraudCheckService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventConsumer {

    private final FraudCheckService fraudCheckService;
    private final DecisionRecorder recorder;

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(TransactionEvent event) {
        log.info("Received transaction event [{}] for fraud check", event.getTransactionId());
        recorder.record(event, fraudCheckService.evaluate(event));
    }
}
