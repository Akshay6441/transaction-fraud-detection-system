package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.CustomRuleRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.CustomRule;
import com.amex.prep.transactionservice.repository.CustomRuleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomRuleServiceTest {

    private final CustomRuleRepository repository = mock(CustomRuleRepository.class);
    private final CustomRuleService service =
            new CustomRuleService(repository, mock(AuditService.class), new ObjectMapper());

    private CustomRuleRequest request(String field, String operator, String value) {
        CustomRuleRequest request = new CustomRuleRequest();
        request.setName("Test");
        request.setAction("REVIEW");
        request.setConditions(List.of(new CustomRuleRequest.Condition(field, operator, value)));
        return request;
    }

    @Test
    void create_keepsTheConditions() {
        when(repository.save(any(CustomRule.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(request("AMOUNT", "GT", "100.50"), "admin").conditions())
                .containsExactly(new CustomRuleRequest.Condition("AMOUNT", "GT", "100.50"));
    }

    @Test
    void create_rejectsConditionsThatCannotWork() {
        for (CustomRuleRequest bad : List.of(request("COLOUR", "EQ", "red"),
                request("AMOUNT", "CONTAINS", "1"), request("AMOUNT", "GT", "lots"),
                request("NEW_DEVICE", "EQ", "maybe"))) {
            assertThatThrownBy(() -> service.create(bad, "admin")).isInstanceOf(ApiException.class);
        }
    }
}
