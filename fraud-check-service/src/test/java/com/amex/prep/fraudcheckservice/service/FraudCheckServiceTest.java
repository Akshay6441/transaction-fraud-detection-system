package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.model.CustomRule;
import com.amex.prep.fraudcheckservice.repository.CustomRuleRepository;
import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.FraudRule;
import com.amex.prep.fraudcheckservice.model.ListEntry;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.FraudRuleRepository;
import com.amex.prep.fraudcheckservice.repository.ListEntryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FraudCheckServiceTest {

    private final FraudRuleRepository rules = mock(FraudRuleRepository.class);
    private final CustomerHistoryService histories = mock(CustomerHistoryService.class);
    private final MlScoringClient model = mock(MlScoringClient.class);
    private final ListEntryRepository lists = mock(ListEntryRepository.class);
    private final CustomRuleRepository custom = mock(CustomRuleRepository.class);
    private final SanctionsScreener screener = mock(SanctionsScreener.class);
    private final FraudCheckService service =
            new FraudCheckService(rules, histories, model, new ObjectMapper(), lists, custom, screener);

    private FraudDecision evaluate(String amount, String country, CustomerHistory history,
                                   Double probability, FraudRule... active) {
        TransactionEvent event = TransactionEvent.builder()
                .transactionId("txn-1").customerId("a").country(country)
                .amount(new BigDecimal(amount)).createdAt(Instant.now()).build();
        when(rules.findAll()).thenReturn(List.of(active));
        when(histories.load(event)).thenReturn(history);
        when(model.score(any())).thenReturn(Optional.ofNullable(probability)
                .map(p -> new MlScoringClient.Score(p, List.of())));
        return service.evaluate(event);
    }

    private static FraudRule rule(String code, String threshold) {
        return new FraudRule(code, true, new BigDecimal(threshold));
    }

    private static final CustomerHistory NEW_CUSTOMER = new CustomerHistory(0, 0, 0, false);

    @Test
    void approves_whenNoRuleTriggers() {
        FraudDecision decision = evaluate("100", "IN", NEW_CUSTOMER, 0.01,
                rule("HIGH_AMOUNT", "50000"), rule("MODEL_SCORE", "0.5"));

        assertThat(decision.status()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(decision.source()).isEqualTo("MODEL_AND_RULES");
        assertThat(decision.details()).contains("\"features\"", "\"txns_last_10_min\":0");
    }

    @Test
    void usesConfiguredModelThreshold() {
        FraudDecision decision = evaluate("100", "IN", NEW_CUSTOMER, 0.3, rule("MODEL_SCORE", "0.25"));

        assertThat(decision.status()).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
        assertThat(decision.reason()).contains("Model risk score");
    }

    @Test
    void explainsEveryTriggeredRule() {
        CustomerHistory history = new CustomerHistory(4, 5, 100, true);

        FraudDecision decision = evaluate("20000", "US", history, null,
                rule("VELOCITY", "3"), rule("AMOUNT_SPIKE", "5"),
                rule("NEW_DEVICE", "10000"), rule("FOREIGN_COUNTRY", "5000"));

        assertThat(decision.details()).contains(
                "Rapid payments", "Unusual amount", "New device", "Foreign payment");
        assertThat(decision.source()).isEqualTo("RULES");
        assertThat(decision.riskScore()).isNull();
    }

    @Test
    void blockListWinsOverAllowList() {
        when(lists.findBySubjectValueIn(any())).thenReturn(List.of(
                new ListEntry(1L, "ALLOW", "CUSTOMER", "a"),
                new ListEntry(2L, "BLOCK", "DEVICE", "laptop-9")));
        TransactionEvent event = TransactionEvent.builder().transactionId("txn-1").customerId("a")
                .deviceId("Laptop-9").amount(new BigDecimal("10")).createdAt(Instant.now()).build();

        FraudDecision decision = service.evaluate(event);

        assertThat(decision.status()).isEqualTo(TransactionStatus.REJECTED);
        assertThat(decision.source()).isEqualTo("BLOCK_LIST");
    }

    @Test
    void allowListSkipsTheRules() {
        when(lists.findBySubjectValueIn(any())).thenReturn(List.of(
                new ListEntry(1L, "ALLOW", "CUSTOMER", "a")));

        FraudDecision decision = evaluate("90000", "IN", NEW_CUSTOMER, null,
                rule("HIGH_AMOUNT", "50000"));

        assertThat(decision.status()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(decision.source()).isEqualTo("ALLOW_LIST");
    }

    @Test
    void customRuleCanRejectWhenAllConditionsMatch() {
        when(custom.findByEnabledTrue()).thenReturn(List.of(new CustomRule(1L, "Abroad", """
                [{"field":"AMOUNT","operator":"GT","value":"50"},
                 {"field":"COUNTRY","operator":"EQ","value":"us"}]""", "REJECT", true)));

        assertThat(evaluate("100", "US", NEW_CUSTOMER, null).status())
                .isEqualTo(TransactionStatus.REJECTED);
        assertThat(evaluate("100", "IN", NEW_CUSTOMER, null).status())
                .isEqualTo(TransactionStatus.APPROVED);
    }

    @Test
    void sanctionsMatchOverridesTheAllowList() {
        when(lists.findBySubjectValueIn(any())).thenReturn(List.of(
                new ListEntry(1L, "ALLOW", "CUSTOMER", "a")));
        when(screener.match(any(), any(), anyDouble())).thenReturn(Optional.of("Name match"));

        FraudDecision decision = evaluate("10", "IN", NEW_CUSTOMER, null, rule("SANCTIONS", "0.85"));

        assertThat(decision.status()).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
        assertThat(decision.reason()).contains("Sanctions screening");
    }

    @Test
    void screeningAllowsSmallSpellingDifferencesOnly() {
        assertThat(SanctionsScreener.similarity("Petrov, Ivan Example", "ivan example petrov")).isEqualTo(1);
        assertThat(SanctionsScreener.similarity("Ivan Exampel Petrov", "ivan example petrov"))
                .isGreaterThan(0.85);
        assertThat(SanctionsScreener.similarity("Asha Rao", "ivan example petrov")).isLessThan(0.5);
    }

    @Test
    void recognisesThrowawayEmailsAndInventedPhones() {
        assertThat(ContactChecks.disposableEmail("a@Mailinator.com")).isTrue();
        assertThat(ContactChecks.disposableEmail("a@gmail.com")).isFalse();
        assertThat(ContactChecks.suspiciousPhone("+919999999999")).isTrue();
        assertThat(ContactChecks.suspiciousPhone("1234567890")).isTrue();
        assertThat(ContactChecks.suspiciousPhone("+919848012345")).isFalse();
    }

    @Test
    void ignoresDisabledRules() {
        FraudDecision decision = evaluate("90000", "IN", NEW_CUSTOMER, null,
                new FraudRule("HIGH_AMOUNT", false, new BigDecimal("50000")));

        assertThat(decision.status()).isEqualTo(TransactionStatus.APPROVED);
    }

    @Test
    void unreachableModelReturnsNoScore() {
        MlScoringClient unreachable = new MlScoringClient("http://localhost:1", "");

        assertThat(unreachable.score(new MlScoringClient.Features(
                1, 1, 0, 1, false, false, "OTHER"))).isEmpty();
    }
}
