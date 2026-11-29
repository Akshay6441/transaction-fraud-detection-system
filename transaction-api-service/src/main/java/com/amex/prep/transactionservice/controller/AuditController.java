package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.PageResponse;
import com.amex.prep.transactionservice.model.AuditEntry;
import com.amex.prep.transactionservice.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    public PageResponse<AuditEntry> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return auditService.list(page, size);
    }
}
