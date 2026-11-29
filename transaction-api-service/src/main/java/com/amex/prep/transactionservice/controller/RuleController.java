package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.RuleUpdateRequest;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.service.RuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;

    @GetMapping
    public List<FraudRule> list() {
        return ruleService.list();
    }

    @PutMapping("/{code}")
    public FraudRule update(@PathVariable("code") String code,
                            @Valid @RequestBody RuleUpdateRequest request, Principal principal) {
        return ruleService.update(code, request, principal.getName());
    }
}
