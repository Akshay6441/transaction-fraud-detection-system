package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.RuleUpdateRequest;
import com.amex.prep.transactionservice.exception.RuleException;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RuleService {

    private final FraudRuleRepository repository;

    public List<FraudRule> list() {
        return repository.findAll(Sort.by("code"));
    }

    public FraudRule update(String code, RuleUpdateRequest request, String user) {
        FraudRule rule = repository.findById(code)
                .orElseThrow(() -> new RuleException(HttpStatus.NOT_FOUND, "Rule not found: " + code));
        if (code.equals("MODEL_SCORE") && request.getThreshold().compareTo(BigDecimal.ONE) > 0) {
            throw new RuleException(HttpStatus.BAD_REQUEST, "The model score threshold cannot exceed 1");
        }
        rule.setEnabled(request.getEnabled());
        rule.setThreshold(request.getThreshold());
        rule.setUpdatedBy(user);
        rule.setUpdatedAt(Instant.now());
        return repository.save(rule);
    }
}
