package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ModelServiceTest {

    @Test
    void labelsRejectedPaymentsAsFraudAndSkipsOnesWithoutInputs() {
        TransactionRepository transactions = mock(TransactionRepository.class);
        String details = "{\"features\":{\"amount\":10.0,\"foreign\":false}}";
        when(transactions.findTop5000ByReviewedByIsNotNullOrderByReviewedAtDesc()).thenReturn(List.of(
                Transaction.builder().status(TransactionStatus.REJECTED).decisionDetails(details).build(),
                Transaction.builder().status(TransactionStatus.APPROVED).decisionDetails(details).build(),
                Transaction.builder().status(TransactionStatus.APPROVED).decisionDetails("{}").build()));
        ModelService service = new ModelService(transactions, mock(ModelClient.class),
                new ObjectMapper(), mock(AuditService.class));

        List<Map<String, Object>> examples = service.examples();

        assertThat(examples).extracting(e -> e.get("is_fraud")).containsExactly(true, false);
        assertThat(examples.get(0)).containsEntry("amount", 10.0);
    }
}
