package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.TransactionRequest;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.service.TransactionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionService transactionService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createTransaction_returns201_withValidRequest() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setCardHolderName("Akshay");
        request.setMerchantName("Diwali Bazaar");
        request.setAmount(new BigDecimal("1200"));
        request.setCurrency("INR");

        Transaction saved = Transaction.builder()
                .id("txn-1")
                .cardHolderName("Akshay")
                .merchantName("Diwali Bazaar")
                .amount(new BigDecimal("1200"))
                .currency("INR")
                .status(TransactionStatus.PENDING)
                .createdAt(Instant.now())
                .build();

        when(transactionService.createTransaction(any())).thenReturn(saved);

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("txn-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createTransaction_returns400_whenAmountMissing() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setCardHolderName("Akshay");
        request.setMerchantName("Diwali Bazaar");
        request.setCurrency("INR");
        // amount intentionally left null

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTransaction_returns400_whenCurrencyInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cardHolderName\":\"Akshay\",\"merchantName\":\"Bazaar\","
                                + "\"amount\":100,\"currency\":\"rupees\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.currency").exists());
    }

    @Test
    void createTransaction_returns400_whenJsonMalformed() throws Exception {
        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTransaction_returns200_whenFound() throws Exception {
        Transaction existing = Transaction.builder()
                .id("txn-2")
                .cardHolderName("Akshay")
                .merchantName("Diwali Bazaar")
                .amount(new BigDecimal("500"))
                .currency("INR")
                .status(TransactionStatus.APPROVED)
                .createdAt(Instant.now())
                .build();

        when(transactionService.getTransaction("txn-2")).thenReturn(existing);

        mockMvc.perform(get("/api/v1/transactions/txn-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }
}
