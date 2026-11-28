package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository repository;

    @Test
    void updateStatusIfCurrent_allowsOnlyOneDecision() {
        String id = repository.saveAndFlush(Transaction.builder()
                .cardHolderName("Akshay")
                .merchantName("Diwali Bazaar")
                .amount(new BigDecimal("75000"))
                .currency("INR")
                .status(TransactionStatus.FLAGGED_FOR_REVIEW)
                .createdAt(Instant.now())
                .build()).getId();

        int first = repository.updateStatusIfCurrent(
                id, TransactionStatus.FLAGGED_FOR_REVIEW, TransactionStatus.APPROVED, Instant.now(), "analyst", "ok");
        int second = repository.updateStatusIfCurrent(
                id, TransactionStatus.FLAGGED_FOR_REVIEW, TransactionStatus.REJECTED, Instant.now(), "admin", null);

        assertThat(first).isEqualTo(1);
        assertThat(second).isZero();
        assertThat(repository.findById(id).orElseThrow().getStatus()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(repository.findByStatusOrderByCreatedAtDesc(TransactionStatus.FLAGGED_FOR_REVIEW)).isEmpty();
    }
}
