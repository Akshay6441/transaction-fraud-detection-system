package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.model.CustomRule;
import com.amex.prep.fraudcheckservice.repository.CustomRuleRepository;
import lombok.extern.slf4j.Slf4j;
import java.util.HashMap;
import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.FraudRule;
import com.amex.prep.fraudcheckservice.model.ListEntry;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.FraudRuleRepository;
import com.amex.prep.fraudcheckservice.repository.ListEntryRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Applies the configured rules and the model; any triggered rule sends the payment to review. */
@Service
@RequiredArgsConstructor
@Slf4j
public class FraudCheckService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final FraudRuleRepository ruleRepository;
    private final CustomerHistoryService historyService;
    private final MlScoringClient mlScoringClient;
    private final ObjectMapper objectMapper;
    private final ListEntryRepository listRepository;
    private final CustomRuleRepository customRuleRepository;
    private final SanctionsScreener screener;

    private record Triggered(String name, String detail) {
    }

    public FraudDecision evaluate(TransactionEvent event) {
        List<FraudRule> configured = ruleRepository.findAll();
        Optional<Triggered> sanctioned = configured.stream()
                .filter(r -> r.isEnabled() && r.getCode().equals("SANCTIONS"))
                .findFirst()
                .flatMap(r -> screener.match(event.getCardHolderName(), event.getMerchantName(),
                        r.getThreshold().doubleValue()))
                .map(detail -> new Triggered("Sanctions screening", detail));
        Optional<FraudDecision> listed = listDecision(event);
        // An allow-list entry does not excuse a name that needs sanctions review.
        if (listed.isPresent() && (listed.get().status() == TransactionStatus.REJECTED || sanctioned.isEmpty())) {
            return listed.get();
        }
        CustomerHistory history = historyService.load(event);
        double amount = event.getAmount().doubleValue();
        boolean foreign = event.getCountry() != null && !event.getCountry().equals("IN");
        double ratio = history.approvedCount() > 0 && history.averageAmount() > 0
                ? amount / history.averageAmount() : 1.0;
        Instant time = event.getCreatedAt() == null ? Instant.now() : event.getCreatedAt();

        MlScoringClient.Features features = new MlScoringClient.Features(
                amount, time.atZone(ZONE).getHour(), history.recentCount(), ratio, history.newDevice(),
                foreign, event.getMerchantCategory() == null ? "OTHER" : event.getMerchantCategory());
        Optional<MlScoringClient.Score> score = mlScoringClient.score(features);

        long shared = historyService.sharedUsers(event);
        List<Triggered> triggered = new ArrayList<>();
        sanctioned.ifPresent(triggered::add);
        for (FraudRule rule : configured) {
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
                case "DISPOSABLE_EMAIL" -> {
                    if (ContactChecks.disposableEmail(event.getEmail()) && amount > limit) {
                        triggered.add(new Triggered("Disposable email",
                                "Throwaway email address and amount above INR " + limitText));
                    }
                }
                case "FAKE_PHONE" -> {
                    if (ContactChecks.suspiciousPhone(event.getPhone()) && amount > limit) {
                        triggered.add(new Triggered("Suspicious phone number",
                                "Number looks invented and amount above INR " + limitText));
                    }
                }
                case "SHARED_CONTACT" -> {
                    if (shared >= limit) {
                        triggered.add(new Triggered("Shared contact details",
                                "Device, email, phone or IP also used by " + shared + " other customers"));
                    }
                }
                default -> {
                    // Sanctions are handled above; unknown codes are ignored.
                }
            }
        }

        Map<String, Object> facts = new HashMap<>();
        facts.put("AMOUNT", amount);
        facts.put("HOUR", time.atZone(ZONE).getHour());
        facts.put("RECENT_COUNT", history.recentCount());
        facts.put("AMOUNT_RATIO", ratio);
        facts.put("NEW_DEVICE", history.newDevice());
        facts.put("COUNTRY", event.getCountry());
        facts.put("CATEGORY", event.getMerchantCategory());
        facts.put("MERCHANT", event.getMerchantName());
        facts.put("CUSTOMER", event.getCustomerId());
        facts.put("EMAIL_DOMAIN", ContactChecks.domain(event.getEmail()));
        facts.put("IP_ADDRESS", event.getIpAddress());
        facts.put("SHARED_USERS", shared);
        boolean reject = false;
        for (CustomRule rule : customRuleRepository.findByEnabledTrue()) {
            List<CustomRuleMatcher.Condition> conditions = conditions(rule);
            if (CustomRuleMatcher.matches(conditions, facts)) {
                triggered.add(new Triggered("Custom: " + rule.getName(),
                        CustomRuleMatcher.describe(conditions)));
                reject |= "REJECT".equals(rule.getAction());
            }
        }

        String reason = triggered.isEmpty()
                ? "No rule was triggered"
                : "Triggered: " + String.join(", ", triggered.stream().map(Triggered::name).toList());
        if (score.isEmpty()) {
            reason += " (model unavailable)";
        }
        List<MlScoringClient.Factor> factors = score.map(MlScoringClient.Score::reasons).orElse(null);
        TransactionStatus status = triggered.isEmpty() ? TransactionStatus.APPROVED
                : reject ? TransactionStatus.REJECTED : TransactionStatus.FLAGGED_FOR_REVIEW;
        // The reason column holds 255 characters; the details keep the full list.
        if (reason.length() > 255) {
            reason = reason.substring(0, 252) + "...";
        }
        return new FraudDecision(
                status,
                score.map(MlScoringClient.Score::probability).orElse(null),
                score.isPresent() ? "MODEL_AND_RULES" : "RULES",
                reason,
                details(triggered, factors == null ? List.of() : factors, features));
    }

    private List<CustomRuleMatcher.Condition> conditions(CustomRule rule) {
        try {
            return List.of(objectMapper.readValue(rule.getConditions(), CustomRuleMatcher.Condition[].class));
        } catch (JsonProcessingException e) {
            log.warn("Skipping custom rule {} with unreadable conditions", rule.getId());
            return List.of();
        }
    }

    /** A list match decides immediately. If both lists match, the block list wins. */
    private Optional<FraudDecision> listDecision(TransactionEvent event) {
        Map<String, String> subjects = new LinkedHashMap<>();
        addSubject(subjects, "CUSTOMER", event.getCustomerId());
        addSubject(subjects, "DEVICE", event.getDeviceId());
        addSubject(subjects, "MERCHANT", event.getMerchantName());
        addSubject(subjects, "EMAIL", event.getEmail());
        addSubject(subjects, "PHONE", event.getPhone());
        addSubject(subjects, "IP", event.getIpAddress());
        if (subjects.isEmpty()) {
            return Optional.empty();
        }
        List<ListEntry> matches = listRepository.findBySubjectValueIn(subjects.values()).stream()
                .filter(e -> e.getSubjectValue().equals(subjects.get(e.getSubjectType())))
                .toList();
        return matches.stream().filter(e -> e.getListType().equals("BLOCK")).findFirst()
                .or(() -> matches.stream().findFirst())
                .map(entry -> {
                    boolean blocked = entry.getListType().equals("BLOCK");
                    String name = blocked ? "Block list" : "Allow list";
                    String detail = entry.getSubjectType().charAt(0)
                            + entry.getSubjectType().substring(1).toLowerCase(Locale.ROOT)
                            + " " + entry.getSubjectValue() + " is on the " + name.toLowerCase(Locale.ROOT);
                    return new FraudDecision(
                            blocked ? TransactionStatus.REJECTED : TransactionStatus.APPROVED,
                            null, blocked ? "BLOCK_LIST" : "ALLOW_LIST", detail,
                            details(blocked ? List.of(new Triggered(name, detail)) : List.of(),
                                    List.of(), null));
                });
    }

    private static void addSubject(Map<String, String> subjects, String type, String value) {
        if (value != null && !value.isBlank()) {
            subjects.put(type, value.trim().toLowerCase(Locale.ROOT));
        }
    }

    /** The model inputs are kept so that analyst decisions can be used for retraining. */
    private String details(List<Triggered> rules, List<MlScoringClient.Factor> factors,
                           MlScoringClient.Features features) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("rules", rules);
        details.put("factors", factors);
        if (features != null) {
            details.put("features", features);
        }
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise decision details", e);
        }
    }
}
