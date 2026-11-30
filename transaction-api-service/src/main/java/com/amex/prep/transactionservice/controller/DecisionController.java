package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.service.DecisionClient;
import com.amex.prep.transactionservice.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/decisions")
@RequiredArgsConstructor
public class DecisionController {

    private final TransactionService transactionService;
    private final DecisionClient decisionClient;

    /** 201 with the decision, or 202 with a pending payment if it will be decided shortly. */
    @PostMapping
    public ResponseEntity<Transaction> decide(@Valid @RequestBody TransactionRequest request,
                                              Principal principal) {
        Transaction payment = transactionService.createTransaction(request, principal.getName());
        if (decisionClient.evaluate(TransactionService.eventFor(payment))) {
            payment = transactionService.getTransaction(payment.getId());
        }
        HttpStatus status = payment.getStatus() == TransactionStatus.PENDING
                ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(payment);
    }
}
