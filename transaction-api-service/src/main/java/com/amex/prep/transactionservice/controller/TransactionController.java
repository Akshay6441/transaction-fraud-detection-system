package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.ReviewRequest;
import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<Transaction> createTransaction(@Valid @RequestBody TransactionRequest request) {
        Transaction created = transactionService.createTransaction(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable String id) {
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
                                                         @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(transactionService.reviewTransaction(id, request.getDecision()));
    }
}
