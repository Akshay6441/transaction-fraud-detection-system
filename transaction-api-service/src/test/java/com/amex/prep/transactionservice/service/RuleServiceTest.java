package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.RuleUpdateRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.repository.FraudRuleRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleServiceTest {

    private final FraudRuleRepository repository = mock(FraudRuleRepository.class);
    private final RuleService service = new RuleService(repository, mock(AuditService.class));

    private RuleUpdateRequest request(String threshold) {
        RuleUpdateRequest request = new RuleUpdateRequest();
        request.setEnabled(false);
        request.setThreshold(new BigDecimal(threshold));
        return request;
    }

    private FraudRule stored(String code) {
        FraudRule rule = new FraudRule(code, "n", "d", true, BigDecimal.ONE, null, null);
        when(repository.findById(code)).thenReturn(Optional.of(rule));
        when(repository.save(rule)).thenReturn(rule);
        return rule;
    }

    @Test
    void update_recordsWhoChangedTheRule() {
        stored("HIGH_AMOUNT");

        FraudRule result = service.update("HIGH_AMOUNT", request("1000"), "admin");

        assertThat(result.isEnabled()).isFalse();
        assertThat(result.getUpdatedBy()).isEqualTo("admin");
    }

    @Test
    void modelThresholdAboveOneIsRejected() {
        stored("MODEL_SCORE");

        assertThatThrownBy(() -> service.update("MODEL_SCORE", request("2"), "admin"))
                .isInstanceOf(ApiException.class);
    }
}
