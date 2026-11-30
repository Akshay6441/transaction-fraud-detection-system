package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.RuleUpdateRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RuleService {

    private final FraudRuleRepository repository;
    private final AuditService audit;

    public List<FraudRule> list() {
        return repository.findAll(Sort.by("code"));
    }

    @Transactional
    public FraudRule update(String code, RuleUpdateRequest request, String user) {
        FraudRule rule = repository.findById(code)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Rule not found: " + code));
        if (code.equals("SANCTIONS") && request.getThreshold().compareTo(new BigDecimal("0.5")) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The name match limit cannot be below 0.5");
        }
        if ((code.equals("MODEL_SCORE") || code.equals("SANCTIONS"))
                && request.getThreshold().compareTo(BigDecimal.ONE) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This limit cannot exceed 1");
        }
        rule.setEnabled(request.getEnabled());
        rule.setThreshold(request.getThreshold());
        rule.setUpdatedBy(user);
        rule.setUpdatedAt(Instant.now());
        FraudRule saved = repository.save(rule);
        audit.record(user, "RULE_UPDATED", code, (request.getEnabled() ? "enabled" : "disabled")
                + ", limit " + request.getThreshold().toPlainString());
        return saved;
    }
}
