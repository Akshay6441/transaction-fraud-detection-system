package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.RulePreview;
import com.amex.prep.transactionservice.dto.RuleUpdateRequest;
import com.amex.prep.transactionservice.model.FraudRule;
import com.amex.prep.transactionservice.service.RulePreviewService;
import com.amex.prep.transactionservice.service.RuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;
    private final RulePreviewService previewService;

    @GetMapping
    public List<FraudRule> list() {
        return ruleService.list();
    }

    /** Read-only: shows the effect of a limit before it is saved. */
    @GetMapping("/{code}/preview")
    public RulePreview preview(@PathVariable("code") String code,
                               @RequestParam("threshold") BigDecimal threshold) {
        return previewService.preview(code, threshold);
    }

    @PutMapping("/{code}")
    public FraudRule update(@PathVariable("code") String code,
                            @Valid @RequestBody RuleUpdateRequest request, Principal principal) {
        return ruleService.update(code, request, principal.getName());
    }
}
