package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.ModelStatus;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Retrains the payment model from the decisions analysts made. */
@Service
@RequiredArgsConstructor
public class ModelService {

    private final TransactionRepository transactions;
    private final ModelClient client;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public ModelStatus status() {
        List<Map<String, Object>> examples = examples();
        long fraud = examples.stream().filter(e -> Boolean.TRUE.equals(e.get("is_fraud"))).count();
        Map<String, Object> model;
        try {
            model = client.info();
        } catch (ApiException e) {
            model = null;
        }
        return new ModelStatus(fraud, examples.size() - fraud, model);
    }

    public Map<String, Object> retrain(String user) {
        Map<String, Object> result = client.retrain(examples());
        boolean accepted = Boolean.TRUE.equals(result.get("accepted"));
        audit.record(user, accepted ? "MODEL_RETRAINED" : "MODEL_UNCHANGED", "payment model",
                result.get("examples") + " reviewed payments");
        return result;
    }

    public Map<String, Object> reset(String user) {
        Map<String, Object> result = client.reset();
        audit.record(user, "MODEL_RESET", "payment model", "Built-in model in use");
        return result;
    }

    /** The latest payments a person decided, with the model inputs recorded at the time. */
    List<Map<String, Object>> examples() {
        List<Map<String, Object>> examples = new ArrayList<>();
        for (Transaction txn : transactions.findTop5000ByReviewedByIsNotNullOrderByReviewedAtDesc()) {
            boolean decided = txn.getStatus() == TransactionStatus.APPROVED
                    || txn.getStatus() == TransactionStatus.REJECTED;
            if (!decided || txn.getDecisionDetails() == null) {
                continue;
            }
            try {
                JsonNode features = objectMapper.readTree(txn.getDecisionDetails()).path("features");
                if (features.isObject()) {
                    Map<String, Object> example = objectMapper.convertValue(features,
                            new TypeReference<LinkedHashMap<String, Object>>() {
                            });
                    example.put("is_fraud", txn.getStatus() == TransactionStatus.REJECTED);
                    examples.add(example);
                }
            } catch (JsonProcessingException e) {
                // Details written by an older version cannot be used.
            }
        }
        return examples;
    }
}
