package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.CustomRuleRequest;
import com.amex.prep.transactionservice.dto.CustomRuleResponse;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.CustomRule;
import com.amex.prep.transactionservice.repository.CustomRuleRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomRuleService {

    private static final int MAX_RULES = 50;

    private final CustomRuleRepository repository;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public List<CustomRuleResponse> list() {
        return repository.findAll(Sort.by("id")).stream().map(this::response).toList();
    }

    @Transactional
    public CustomRuleResponse create(CustomRuleRequest request, String user) {
        if (repository.count() >= MAX_RULES) {
            throw new ApiException(HttpStatus.CONFLICT, "Delete a rule first; the limit is " + MAX_RULES);
        }
        for (CustomRuleRequest.Condition c : request.getConditions()) {
            ConditionField field = Arrays.stream(ConditionField.values())
                    .filter(f -> f.name().equals(c.field())).findFirst()
                    .orElseThrow(() -> invalid(c));
            if (!field.accepts(c.operator(), c.value())) {
                throw invalid(c);
            }
        }
        try {
            CustomRule saved = repository.save(new CustomRule(null, request.getName().trim(),
                    objectMapper.writeValueAsString(request.getConditions()), request.getAction(),
                    true, user, Instant.now()));
            audit.record(user, "CUSTOM_RULE_CREATED", saved.getName(), saved.getConditions());
            return response(saved);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not save the conditions", e);
        }
    }

    @Transactional
    public CustomRuleResponse setEnabled(Long id, boolean enabled, String user) {
        CustomRule rule = find(id);
        rule.setEnabled(enabled);
        repository.save(rule);
        audit.record(user, "CUSTOM_RULE_UPDATED", rule.getName(), enabled ? "enabled" : "disabled");
        return response(rule);
    }

    @Transactional
    public void delete(Long id, String user) {
        CustomRule rule = find(id);
        repository.delete(rule);
        audit.record(user, "CUSTOM_RULE_DELETED", rule.getName(), rule.getConditions());
    }

    private CustomRule find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rule not found"));
    }

    private static ApiException invalid(CustomRuleRequest.Condition c) {
        return new ApiException(HttpStatus.BAD_REQUEST,
                "Invalid condition: " + c.field() + " " + c.operator() + " " + c.value());
    }

    private CustomRuleResponse response(CustomRule rule) {
        try {
            return new CustomRuleResponse(rule.getId(), rule.getName(), rule.getAction(),
                    rule.isEnabled(), rule.getCreatedBy(), Arrays.asList(objectMapper.readValue(
                            rule.getConditions(), CustomRuleRequest.Condition[].class)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored conditions are not readable", e);
        }
    }
}
