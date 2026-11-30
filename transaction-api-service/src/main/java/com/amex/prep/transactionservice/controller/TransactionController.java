package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.PageResponse;
import com.amex.prep.transactionservice.dto.ReviewRequest;
import com.amex.prep.transactionservice.dto.StatsResponse;
import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@Valid @RequestBody TransactionRequest request,
                                                         Principal principal) {
        Transaction created = transactionService.createTransaction(request, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/search")
    public PageResponse<Transaction> search(
            @RequestParam(name = "status", required = false) TransactionStatus status,
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "mine", defaultValue = "false") boolean mine,
            Principal principal) {
        return transactionService.search(status, q, mine ? principal.getName() : null, page, size);
    }

    @GetMapping("/stats")
    public StatsResponse stats() {
        return transactionService.stats();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable("id") String id) {
        return ResponseEntity.ok(transactionService.getTransaction(id));
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getAllTransactions(
            @RequestParam(name = "status", required = false) TransactionStatus status) {
        return ResponseEntity.ok(status == null
                ? transactionService.getAllTransactions()
                : transactionService.getTransactionsByStatus(status));
    }

    @PatchMapping("/{id}/review")
    public ResponseEntity<Transaction> reviewTransaction(@PathVariable("id") String id,
                                                         @Valid @RequestBody ReviewRequest request,
                                                         Principal principal) {
        return ResponseEntity.ok(transactionService.reviewTransaction(
                id, request.getDecision(), principal.getName(), request.getNote()));
    }
}
