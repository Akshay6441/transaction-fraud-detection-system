package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.ModelStatus;
import com.amex.prep.transactionservice.service.ModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/model")
@RequiredArgsConstructor
public class ModelController {

    private final ModelService service;

    @GetMapping
    public ModelStatus status() {
        return service.status();
    }

    @PostMapping("/retrain")
    public Map<String, Object> retrain(Principal principal) {
        return service.retrain(principal.getName());
    }

    @PostMapping("/reset")
    public Map<String, Object> reset(Principal principal) {
        return service.reset(principal.getName());
    }
}
