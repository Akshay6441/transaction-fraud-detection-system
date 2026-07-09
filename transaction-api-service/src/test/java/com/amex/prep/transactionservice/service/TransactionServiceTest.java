package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.kafka.TransactionProducer;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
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
    private TransactionProducer transactionProducer;

    @InjectMocks
    private TransactionService transactionService;

    private TransactionRequest request;

    @BeforeEach
    void setUp() {
        request = new TransactionRequest();
        request.setCardHolderName("Akshay");
        request.setMerchantName("Diwali Bazaar Store");
        request.setAmount(new BigDecimal("2500.00"));
        request.setCurrency("INR");
    }

    @Test
    void createTransaction_savesAsPendingAndPublishesEvent() {
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> {
                    Transaction t = invocation.getArgument(0);
                    t.setId("txn-123");
                    return t;
                });

        Transaction result = transactionService.createTransaction(request);

        assertThat(result.getId()).isEqualTo("txn-123");
        assertThat(result.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(result.getCardHolderName()).isEqualTo("Akshay");

        verify(transactionProducer, times(1)).publish(any());
    }

    @Test
    void getTransaction_returnsTransaction_whenFound() {
        Transaction existing = Transaction.builder()
                .id("txn-1")
                .cardHolderName("Akshay")
                .merchantName("Bazaar")
                .amount(new BigDecimal("100"))
                .currency("INR")
                .status(TransactionStatus.APPROVED)
                .createdAt(Instant.now())
                .build();

        when(transactionRepository.findById("txn-1")).thenReturn(Optional.of(existing));

        Transaction result = transactionService.getTransaction("txn-1");

        assertThat(result.getId()).isEqualTo("txn-1");
    }

    @Test
    void getTransaction_throwsException_whenNotFound() {
        when(transactionRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transactionService.getTransaction("missing"))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void getAllTransactions_returnsListFromRepository() {
        Transaction t1 = Transaction.builder().id("1").status(TransactionStatus.APPROVED).build();
        Transaction t2 = Transaction.builder().id("2").status(TransactionStatus.PENDING).build();

        when(transactionRepository.findAll()).thenReturn(List.of(t1, t2));

        List<Transaction> result = transactionService.getAllTransactions();

        assertThat(result).hasSize(2);
    }
}
