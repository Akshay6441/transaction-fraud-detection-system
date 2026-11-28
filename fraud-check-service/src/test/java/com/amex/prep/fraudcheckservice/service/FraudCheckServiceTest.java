package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FraudCheckServiceTest {

    private final MlScoringClient client = mock(MlScoringClient.class);
    private final FraudCheckService service = new FraudCheckService(client, new BigDecimal("50000"));

    private TransactionEvent event(String amount) {
        return new TransactionEvent("txn-1", "Akshay", "Diwali Bazaar", new BigDecimal(amount),
                "INR", Instant.now(), Map.of("Time", 1.0));
    }

    private FraudDecision evaluate(String amount, MlScoringClient.Score score) {
        TransactionEvent event = event(amount);
        when(client.score(event)).thenReturn(Optional.ofNullable(score));
        return service.evaluate(event);
    }

    @Test
    void highAmountIsFlagged_evenIfModelSaysClean() {
        FraudDecision decision = evaluate("75000", new MlScoringClient.Score(0.01, false));

        assertThat(decision.status()).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
    }

    @Test
    void modelCanFlagSmallAmount() {
        FraudDecision decision = evaluate("100", new MlScoringClient.Score(0.99, true));

        assertThat(decision.status()).isEqualTo(TransactionStatus.FLAGGED_FOR_REVIEW);
        assertThat(decision.riskScore()).isEqualTo(0.99);
        assertThat(decision.source()).isEqualTo("ML_AND_RULE");
    }

    @Test
    void fallsBackToRule_whenModelUnavailable() {
        FraudDecision decision = evaluate("2500", null);

        assertThat(decision.status()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(decision.source()).isEqualTo("RULE");
        assertThat(decision.riskScore()).isNull();
    }

    @Test
    void unreachableModelReturnsNoScore() {
        MlScoringClient unreachable = new MlScoringClient("http://localhost:1", "");

        assertThat(unreachable.score(event("10"))).isEmpty();
    }
}
