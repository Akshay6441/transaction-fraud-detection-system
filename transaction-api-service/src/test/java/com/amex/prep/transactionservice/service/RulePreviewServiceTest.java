package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.RulePreview;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.FraudRuleRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RulePreviewServiceTest {

    private final FraudRuleRepository rules = mock(FraudRuleRepository.class);
    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final RulePreviewService service = new RulePreviewService(rules, transactions);

    private Transaction payment(String amount, int minutesAgo, String source) {
        return Transaction.builder().customerId("a").amount(new BigDecimal(amount))
                .status(TransactionStatus.APPROVED).decisionSource(source)
                .createdAt(Instant.now().minus(Duration.ofMinutes(minutesAgo))).build();
    }

    private RulePreview preview(String code, String current, String proposed, Transaction... newestFirst) {
        when(rules.findById(code)).thenReturn(Optional.of(
                new FraudRule(code, "n", "d", true, new BigDecimal(current), null, null)));
        when(transactions.findTop5000ByOrderByCreatedAtDesc()).thenReturn(List.of(newestFirst));
        return service.preview(code, new BigDecimal(proposed));
    }

    @Test
    void comparesCurrentAndProposedLimits_ignoringListDecisions() {
        RulePreview result = preview("HIGH_AMOUNT", "1000", "100",
                payment("5000", 1, "ALLOW_LIST"), payment("2000", 2, "RULES"),
                payment("500", 3, "RULES"), payment("50", 4, "RULES"));

        assertThat(result.examined()).isEqualTo(3);
        assertThat(result.currentFlagged()).isEqualTo(1);
        assertThat(result.proposedFlagged()).isEqualTo(2);
    }

    @Test
    void velocityCountsOnlyTheLastTenMinutes() {
        RulePreview result = preview("VELOCITY", "3", "2",
                payment("1", 1, "RULES"), payment("1", 2, "RULES"),
                payment("1", 3, "RULES"), payment("1", 60, "RULES"));

        assertThat(result.currentFlagged()).isZero();
        assertThat(result.proposedFlagged()).isEqualTo(1);
    }
}
