package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.ReviewRequest;
import com.amex.prep.transactionservice.dto.TransactionEvent;
import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.exception.InvalidReviewStateException;
import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.kafka.TransactionProducer;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionProducer transactionProducer;

    public Transaction createTransaction(TransactionRequest request) {
        Transaction transaction = Transaction.builder()
                .cardHolderName(request.getCardHolderName())
                .merchantName(request.getMerchantName())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(TransactionStatus.PENDING)
                .createdAt(Instant.now())
                .build();

        Transaction saved = transactionRepository.save(transaction);

        // Publish event so the fraud-check consumer can process it asynchronously
        TransactionEvent event = new TransactionEvent(
                saved.getId(),
                saved.getCardHolderName(),
                saved.getMerchantName(),
                saved.getAmount(),
                saved.getCurrency(),
                saved.getCreatedAt()
        );
        transactionProducer.publish(event);

        return saved;
    }

    public Transaction getTransaction(String id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public List<Transaction> getTransactionsByStatus(TransactionStatus status) {
        return transactionRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    public Transaction reviewTransaction(String id, ReviewRequest.Decision decision) {
        int updated = transactionRepository.updateStatusIfCurrent(
                id,
                TransactionStatus.FLAGGED_FOR_REVIEW,
                TransactionStatus.valueOf(decision.name()),
                Instant.now());

        Transaction transaction = getTransaction(id);
        if (updated == 0) {
            throw new InvalidReviewStateException(id, transaction.getStatus());
        }
        return transaction;
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }
}
