package com.amex.prep.transactionservice.dto;

import java.util.List;

public record CustomRuleResponse(Long id, String name, String action, boolean enabled,
                                 String createdBy, List<CustomRuleRequest.Condition> conditions) {
}
