package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.PageResponse;
import com.amex.prep.transactionservice.dto.ReviewRequest;
import com.amex.prep.transactionservice.dto.StatsResponse;
import com.amex.prep.transactionservice.dto.TransactionEvent;
import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.exception.InvalidReviewStateException;
import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.model.OutboxEvent;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.OutboxEventRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    /** Saves the transaction and its event atomically; OutboxPublisher sends it. */
    @Transactional
    public Transaction createTransaction(TransactionRequest request, String createdBy) {
        Transaction saved = transactionRepository.save(Transaction.builder()
                .cardHolderName(request.getCardHolderName())
                .merchantName(request.getMerchantName())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(TransactionStatus.PENDING)
                .createdAt(Instant.now())
                .createdBy(createdBy)
                .customerId(orDefault(request.getCustomerId(), request.getCardHolderName()).toLowerCase(Locale.ROOT))
                .merchantCategory(orDefault(request.getMerchantCategory(), "OTHER"))
                .deviceId(orDefault(request.getDeviceId(), null))
                .country(orDefault(request.getCountry(), "IN"))
                .email(request.getEmail() == null || request.getEmail().isBlank() ? null
                        : request.getEmail().trim().toLowerCase(Locale.ROOT))
                .phone(orDefault(request.getPhone(), null))
                .ipAddress(orDefault(request.getIpAddress(), null))
                .build());

        TransactionEvent event = eventFor(saved);
        try {
            outboxEventRepository.save(new OutboxEvent(UUID.randomUUID().toString(), saved.getId(),
                    objectMapper.writeValueAsString(event), Instant.now(), null));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise transaction event", e);
        }
        audit.record(createdBy, "PAYMENT_CREATED", saved.getId(), null);
        return saved;
    }

    public static TransactionEvent eventFor(Transaction saved) {
        return TransactionEvent.builder()
                .transactionId(saved.getId())
                .cardHolderName(saved.getCardHolderName())
                .merchantName(saved.getMerchantName())
                .amount(saved.getAmount())
                .currency(saved.getCurrency())
                .createdAt(saved.getCreatedAt())
                .customerId(saved.getCustomerId())
                .merchantCategory(saved.getMerchantCategory())
                .deviceId(saved.getDeviceId())
                .country(saved.getCountry())
                .email(saved.getEmail())
                .phone(saved.getPhone())
                .ipAddress(saved.getIpAddress())
                .build();
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public Transaction getTransaction(String id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public List<Transaction> getTransactionsByStatus(TransactionStatus status) {
        return transactionRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    public PageResponse<Transaction> search(TransactionStatus status, String text, String assignee,
                                            int page, int size) {
        Specification<Transaction> filter = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (assignee != null) {
                predicates.add(cb.equal(root.get("assignedTo"), assignee));
            }
            if (text != null && !text.isBlank()) {
                String escaped = text.trim().toLowerCase()
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                String pattern = "%" + escaped + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("merchantName")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("cardHolderName")), pattern, '\\')));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Transaction> result = transactionRepository.findAll(filter, PageRequest.of(
                Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    public StatsResponse stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (TransactionStatus status : TransactionStatus.values()) {
            byStatus.put(status.name(), transactionRepository.countByStatus(status));
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        BigDecimal flaggedAmount = transactionRepository
                .findByStatusOrderByCreatedAtDesc(TransactionStatus.FLAGGED_FOR_REVIEW).stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate first = LocalDate.now(ZoneOffset.UTC).minusDays(6);
        List<Transaction> recent = transactionRepository
                .findByCreatedAtGreaterThanEqual(first.atStartOfDay().toInstant(ZoneOffset.UTC));
        List<StatsResponse.DailyCount> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = first.plusDays(i);
            List<Transaction> onDay = recent.stream()
                    .filter(t -> LocalDate.ofInstant(t.getCreatedAt(), ZoneOffset.UTC).equals(day))
                    .toList();
            // Flagged now, or flagged earlier and since decided by an analyst.
            long flagged = onDay.stream()
                    .filter(t -> t.getStatus() == TransactionStatus.FLAGGED_FOR_REVIEW
                            || t.getReviewedBy() != null)
                    .count();
            days.add(new StatsResponse.DailyCount(day, onDay.size(), flagged));
        }
        return new StatsResponse(total, byStatus, flaggedAmount, days);
    }

    @Transactional
    public Transaction reviewTransaction(String id, ReviewRequest.Decision decision,
                                         String reviewer, String note) {
        int updated = transactionRepository.updateStatusIfCurrent(
                id,
                TransactionStatus.FLAGGED_FOR_REVIEW,
                TransactionStatus.valueOf(decision.name()),
                Instant.now(),
                reviewer,
                note);

        Transaction transaction = getTransaction(id);
        if (updated == 0) {
            throw new InvalidReviewStateException(id, transaction.getStatus());
        }
        audit.record(reviewer, "PAYMENT_" + decision.name(), id, note);
        return transaction;
    }
}
