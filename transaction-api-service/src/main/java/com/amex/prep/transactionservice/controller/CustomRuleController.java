package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.CustomRuleRequest;
import com.amex.prep.transactionservice.dto.CustomRuleResponse;
import com.amex.prep.transactionservice.service.CustomRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/custom-rules")
@RequiredArgsConstructor
public class CustomRuleController {

    private final CustomRuleService service;

    @GetMapping
    public List<CustomRuleResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomRuleResponse create(@Valid @RequestBody CustomRuleRequest request, Principal principal) {
        return service.create(request, principal.getName());
    }

    @PatchMapping("/{id}")
    public CustomRuleResponse setEnabled(@PathVariable("id") Long id,
                                         @RequestParam("enabled") boolean enabled, Principal principal) {
        return service.setEnabled(id, enabled, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id, Principal principal) {
        service.delete(id, principal.getName());
    }
}
