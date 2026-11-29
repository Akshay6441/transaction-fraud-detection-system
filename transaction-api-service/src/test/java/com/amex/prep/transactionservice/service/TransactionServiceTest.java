package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.kafka.OutboxPublisher;
import com.amex.prep.transactionservice.kafka.TransactionProducer;
import com.amex.prep.transactionservice.model.OutboxEvent;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.OutboxEventRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    @Mock
    private TransactionProducer transactionProducer;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private TransactionService service;

    @BeforeEach
    void setUp() {
        service = new TransactionService(transactionRepository, outboxEventRepository, objectMapper,
                mock(AuditService.class));
    }

    @Test
    void createTransaction_savesPendingTransactionAndOutboxEvent() {
        TransactionRequest request = new TransactionRequest();
        request.setCardHolderName("Akshay");
        request.setMerchantName("Diwali Bazaar Store");
        request.setAmount(new BigDecimal("2500.00"));
        request.setCurrency("INR");
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction t = invocation.getArgument(0);
            t.setId("txn-123");
            return t;
        });

        Transaction result = service.createTransaction(request, "admin");

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(result.getCreatedBy()).isEqualTo("admin");
        ArgumentCaptor<OutboxEvent> outbox = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository).save(outbox.capture());
        assertThat(outbox.getValue().getPayload()).contains("txn-123");
    }

    @Test
    void publisher_keepsEventPending_whenKafkaFails() {
        OutboxEvent event = new OutboxEvent("e1", "txn-1", "{\"transactionId\":\"txn-1\"}", Instant.now(), null);
        when(outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        doThrow(new IllegalStateException("down")).when(transactionProducer).publish(any());

        new OutboxPublisher(outboxEventRepository, transactionProducer, objectMapper).publishPending();

        assertThat(event.getPublishedAt()).isNull();
        verify(outboxEventRepository, never()).save(any());
    }

    @Test
    void publisher_marksEventPublished() {
        OutboxEvent event = new OutboxEvent("e1", "txn-1", "{\"transactionId\":\"txn-1\"}", Instant.now(), null);
        when(outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));

        new OutboxPublisher(outboxEventRepository, transactionProducer, objectMapper).publishPending();

        assertThat(event.getPublishedAt()).isNotNull();
        verify(outboxEventRepository).save(event);
    }

    @Test
    void getTransaction_throwsException_whenNotFound() {
        when(transactionRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getTransaction("missing"))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessageContaining("missing");
    }
}
