package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.SanctionsRequest;
import com.amex.prep.transactionservice.model.SanctionEntry;
import com.amex.prep.transactionservice.service.SanctionsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/sanctions")
@RequiredArgsConstructor
public class SanctionsController {

    private final SanctionsService service;

    @GetMapping
    public List<SanctionEntry> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> add(@Valid @RequestBody SanctionsRequest request, Principal principal) {
        return Map.of("added", service.add(request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable("id") Long id, Principal principal) {
        service.remove(id, principal.getName());
    }
}
