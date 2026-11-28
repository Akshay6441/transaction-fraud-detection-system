package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Flags a transaction if the amount rule or the model says so. The rule always
 * applies, so model inputs supplied by a client cannot switch it off.
 */
@Service
public class FraudCheckService {

    private final MlScoringClient mlScoringClient;
    private final BigDecimal highAmountThreshold;

    public FraudCheckService(MlScoringClient mlScoringClient,
                             @Value("${app.fraud.high-amount-threshold}") BigDecimal highAmountThreshold) {
        this.mlScoringClient = mlScoringClient;
        this.highAmountThreshold = highAmountThreshold;
    }

    public FraudDecision evaluate(TransactionEvent event) {
        boolean highAmount = event.getAmount().compareTo(highAmountThreshold) > 0;
        Optional<MlScoringClient.Score> score = mlScoringClient.score(event);
        boolean modelFlag = score.map(MlScoringClient.Score::fraud).orElse(false);

        String reason;
        if (highAmount && modelFlag) {
            reason = "High amount and model marked it as fraud";
        } else if (highAmount) {
            reason = "Amount above review threshold";
        } else if (modelFlag) {
            reason = "Model marked it as fraud";
        } else if (score.isPresent()) {
            reason = "Passed model and amount checks";
        } else if (event.getFeatures() != null) {
            reason = "Model unavailable; passed amount check";
        } else {
            reason = "Passed amount check";
        }

        return new FraudDecision(
                highAmount || modelFlag ? TransactionStatus.FLAGGED_FOR_REVIEW : TransactionStatus.APPROVED,
                score.map(MlScoringClient.Score::probability).orElse(null),
                score.isPresent() ? "ML_AND_RULE" : "RULE",
                reason);
    }
}
