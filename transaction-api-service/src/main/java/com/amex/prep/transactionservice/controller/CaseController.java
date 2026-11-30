package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.AssignRequest;
import com.amex.prep.transactionservice.dto.EvidenceFile;
import com.amex.prep.transactionservice.dto.EvidenceInfo;
import com.amex.prep.transactionservice.dto.EvidenceRequest;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.service.CaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions/{id}")
@RequiredArgsConstructor
public class CaseController {

    private final CaseService caseService;

    @PutMapping("/assignee")
    public Transaction assign(@PathVariable("id") String id, @Valid @RequestBody AssignRequest request,
                              Principal principal) {
        return caseService.assign(id, request.getUsername(), principal.getName());
    }

    @GetMapping("/evidence")
    public List<EvidenceInfo> list(@PathVariable("id") String id) {
        return caseService.list(id);
    }

    @PostMapping("/evidence")
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenceInfo upload(@PathVariable("id") String id, @Valid @RequestBody EvidenceRequest request,
                               Principal principal) {
        return caseService.upload(id, request, principal.getName());
    }

    @GetMapping("/evidence/{evidenceId}")
    public EvidenceFile download(@PathVariable("id") String id,
                                 @PathVariable("evidenceId") Long evidenceId) {
        return caseService.download(id, evidenceId);
    }
}
