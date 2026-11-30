package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.RulePreview;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.FraudRuleRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Replays one rule over stored payments without changing anything. The conditions mirror
 * FraudCheckService in fraud-check-service. History uses each payment's present status, so
 * the result is an estimate where analysts have since decided cases.
 */
@Service
@RequiredArgsConstructor
public class RulePreviewService {

    private static final int DAYS = 30;
    private static final Set<String> REPLAYABLE = Set.of("HIGH_AMOUNT", "VELOCITY", "AMOUNT_SPIKE",
            "NEW_DEVICE", "FOREIGN_COUNTRY", "MODEL_SCORE");

    private final FraudRuleRepository rules;
    private final TransactionRepository transactions;

    /** What is known about a customer before the payment being replayed. */
    private static final class History {
        private final Deque<Instant> recent = new ArrayDeque<>();
        private final Set<String> devices = new HashSet<>();
        private int approved;
        private double total;
    }

    public RulePreview preview(String code, BigDecimal proposed) {
        FraudRule rule = rules.findById(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rule not found: " + code));
        if (!REPLAYABLE.contains(code)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Preview is not available for this rule");
        }
        if (proposed.signum() <= 0
                || code.equals("MODEL_SCORE") && proposed.compareTo(BigDecimal.ONE) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "The limit must be above 0, and at most 1 for the model score");
        }
        List<Transaction> oldestFirst = new ArrayList<>(transactions.findTop5000ByOrderByCreatedAtDesc());
        Collections.reverse(oldestFirst);

        Instant from = Instant.now().minus(Duration.ofDays(DAYS));
        Map<String, History> histories = new HashMap<>();
        int examined = 0;
        int current = 0;
        int next = 0;
        for (Transaction t : oldestFirst) {
            History history = t.getCustomerId() == null ? new History()
                    : histories.computeIfAbsent(t.getCustomerId(), id -> new History());
            Instant windowStart = t.getCreatedAt().minus(Duration.ofMinutes(10));
            while (!history.recent.isEmpty() && history.recent.peekFirst().isBefore(windowStart)) {
                history.recent.removeFirst();
            }
            // Lists decide before the rules, and pending payments are not decided yet.
            boolean ruled = t.getStatus() != TransactionStatus.PENDING
                    && (t.getDecisionSource() == null || !t.getDecisionSource().endsWith("_LIST"));
            if (ruled && !t.getCreatedAt().isBefore(from)) {
                examined++;
                if (flags(code, rule.getThreshold().doubleValue(), t, history)) {
                    current++;
                }
                if (flags(code, proposed.doubleValue(), t, history)) {
                    next++;
                }
            }
            history.recent.addLast(t.getCreatedAt());
            if (t.getStatus() == TransactionStatus.APPROVED) {
                history.approved++;
                history.total += t.getAmount().doubleValue();
                history.devices.add(t.getDeviceId());
            }
        }
        return new RulePreview(DAYS, examined, current, next);
    }

    private static boolean flags(String code, double limit, Transaction t, History history) {
        double amount = t.getAmount().doubleValue();
        return switch (code) {
            case "HIGH_AMOUNT" -> amount > limit;
            case "VELOCITY" -> history.recent.size() >= limit;
            case "AMOUNT_SPIKE" -> history.approved >= 3
                    && amount / (history.total / history.approved) > limit;
            case "NEW_DEVICE" -> history.approved > 0 && t.getDeviceId() != null
                    && !history.devices.contains(t.getDeviceId()) && amount > limit;
            case "FOREIGN_COUNTRY" -> t.getCountry() != null && !t.getCountry().equals("IN")
                    && amount > limit;
            case "MODEL_SCORE" -> t.getRiskScore() != null && t.getRiskScore() >= limit;
            default -> false;
        };
    }
}
