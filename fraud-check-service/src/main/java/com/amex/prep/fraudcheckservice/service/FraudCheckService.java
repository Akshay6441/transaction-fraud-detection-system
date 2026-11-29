package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.FraudRule;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.FraudRuleRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Applies the configured rules and the model; any triggered rule sends the payment to review. */
@Service
@RequiredArgsConstructor
public class FraudCheckService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final FraudRuleRepository ruleRepository;
    private final CustomerHistoryService historyService;
    private final MlScoringClient mlScoringClient;
    private final ObjectMapper objectMapper;

    private record Triggered(String name, String detail) {
    }

    public FraudDecision evaluate(TransactionEvent event) {
        CustomerHistory history = historyService.load(event);
        double amount = event.getAmount().doubleValue();
        boolean foreign = event.getCountry() != null && !event.getCountry().equals("IN");
        double ratio = history.approvedCount() > 0 && history.averageAmount() > 0
                ? amount / history.averageAmount() : 1.0;
        Instant time = event.getCreatedAt() == null ? Instant.now() : event.getCreatedAt();

        Optional<MlScoringClient.Score> score = mlScoringClient.score(new MlScoringClient.Features(
                amount, time.atZone(ZONE).getHour(), history.recentCount(), ratio, history.newDevice(),
                foreign, event.getMerchantCategory() == null ? "OTHER" : event.getMerchantCategory()));

        List<Triggered> triggered = new ArrayList<>();
        for (FraudRule rule : ruleRepository.findAll()) {
            if (!rule.isEnabled()) {
                continue;
            }
            double limit = rule.getThreshold().doubleValue();
            String limitText = rule.getThreshold().stripTrailingZeros().toPlainString();
            switch (rule.getCode()) {
                case "HIGH_AMOUNT" -> {
                    if (amount > limit) {
                        triggered.add(new Triggered("High amount", "Amount is above INR " + limitText));
                    }
                }
                case "VELOCITY" -> {
                    if (history.recentCount() >= limit) {
                        triggered.add(new Triggered("Rapid payments",
                                history.recentCount() + " other payments in the last 10 minutes"));
                    }
                }
                case "AMOUNT_SPIKE" -> {
                    if (history.approvedCount() >= 3 && ratio > limit) {
                        triggered.add(new Triggered("Unusual amount", String.format(Locale.ROOT,
                                "%.1f times this customer's average", ratio)));
                    }
                }
                case "NEW_DEVICE" -> {
                    if (history.newDevice() && amount > limit) {
                        triggered.add(new Triggered("New device",
                                "Unrecognised device and amount above INR " + limitText));
                    }
                }
                case "FOREIGN_COUNTRY" -> {
                    if (foreign && amount > limit) {
                        triggered.add(new Triggered("Foreign payment", "Payment from "
                                + event.getCountry() + " above INR " + limitText));
                    }
                }
                case "MODEL_SCORE" -> score.filter(s -> s.probability() >= limit).ifPresent(s ->
                        triggered.add(new Triggered("Model risk score", String.format(Locale.ROOT,
                                "Model probability %.0f%% reached the %.0f%% limit",
                                s.probability() * 100, limit * 100))));
                default -> {
                    // A rule this version does not know about.
                }
            }
        }

        String reason = triggered.isEmpty()
                ? "No rule was triggered"
                : "Triggered: " + String.join(", ", triggered.stream().map(Triggered::name).toList());
        if (score.isEmpty()) {
            reason += " (model unavailable)";
        }
        List<MlScoringClient.Factor> factors = score.map(MlScoringClient.Score::reasons).orElse(null);
        try {
            return new FraudDecision(
                    triggered.isEmpty() ? TransactionStatus.APPROVED : TransactionStatus.FLAGGED_FOR_REVIEW,
                    score.map(MlScoringClient.Score::probability).orElse(null),
                    score.isPresent() ? "MODEL_AND_RULES" : "RULES",
                    reason,
                    objectMapper.writeValueAsString(Map.of(
                            "rules", triggered,
                            "factors", factors == null ? List.of() : factors)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise decision details", e);
        }
    }
}
