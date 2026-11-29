package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.config.SecurityConfig;
import com.amex.prep.transactionservice.dto.ReviewRequest;
import com.amex.prep.transactionservice.exception.InvalidReviewStateException;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.service.RuleService;
import com.amex.prep.transactionservice.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {TransactionController.class, AuthController.class, RuleController.class})
@Import(SecurityConfig.class)
@WithMockUser(username = "admin", roles = "ADMIN")
class TransactionControllerTest {

    private static final String VALID =
            "{\"cardHolderName\":\"Akshay\",\"merchantName\":\"Bazaar\",\"amount\":1200,\"currency\":\"INR\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionService transactionService;

    @MockBean
    private RuleService ruleService;

    private Transaction transaction(TransactionStatus status) {
        return Transaction.builder().id("txn-1").status(status).build();
    }

    private void expectCreate(String body, int expected) throws Exception {
        mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected));
    }

    @Test
    void create_returns201_forAdmin() throws Exception {
        when(transactionService.createTransaction(any(), eq("admin")))
                .thenReturn(transaction(TransactionStatus.PENDING));
        expectCreate(VALID, 201);
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void create_returns403_forAnalyst() throws Exception {
        expectCreate(VALID, 403);
    }

    @Test
    @WithAnonymousUser
    void api_returns401_withoutLogin() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/txn-1")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithAnonymousUser
    void basicLogin_returnsRole() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").with(httpBasic("analyst", "test-analyst")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("ANALYST"));
        mockMvc.perform(get("/api/v1/auth/me").with(httpBasic("analyst", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void create_returns400_forBadInput() throws Exception {
        expectCreate("{\"cardHolderName\":\"A\",\"merchantName\":\"B\",\"currency\":\"INR\"}", 400);
        expectCreate(VALID.replace("INR", "rupees"), 400);
        expectCreate(VALID.replace("}", ",\"merchantCategory\":\"UNKNOWN\"}"), 400);
        expectCreate("{not json", 400);
    }

    @Test
    void get_returns200_whenFound() throws Exception {
        when(transactionService.getTransaction("txn-1")).thenReturn(transaction(TransactionStatus.APPROVED));
        mockMvc.perform(get("/api/v1/transactions/txn-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void review_returns200_withDecision() throws Exception {
        when(transactionService.reviewTransaction("txn-1", ReviewRequest.Decision.APPROVED, "admin", "ok"))
                .thenReturn(transaction(TransactionStatus.APPROVED));
        mockMvc.perform(patch("/api/v1/transactions/txn-1/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"note\":\"ok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void review_returns400_forDecisionNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/v1/transactions/txn-1/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"PENDING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void review_returns409_whenNotFlagged() throws Exception {
        when(transactionService.reviewTransaction("txn-1", ReviewRequest.Decision.REJECTED, "admin", null))
                .thenThrow(new InvalidReviewStateException("txn-1", TransactionStatus.APPROVED));
        mockMvc.perform(patch("/api/v1/transactions/txn-1/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"REJECTED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = "ANALYST")
    void analystCanReadRules_butNotChangeThem() throws Exception {
        mockMvc.perform(get("/api/v1/rules")).andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/rules/HIGH_AMOUNT").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"threshold\":1000}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ruleUpdate_validatesThreshold() throws Exception {
        mockMvc.perform(put("/api/v1/rules/HIGH_AMOUNT").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":true,\"threshold\":-5}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_returns400_forUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/v1/transactions").param("status", "WRONG"))
                .andExpect(status().isBadRequest());
    }
}
