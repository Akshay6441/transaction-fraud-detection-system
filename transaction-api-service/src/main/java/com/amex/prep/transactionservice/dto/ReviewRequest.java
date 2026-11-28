package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewRequest {

    /** The only outcomes an analyst can choose. */
    public enum Decision {
        APPROVED,
        REJECTED
    }

    @NotNull(message = "decision is required: APPROVED or REJECTED")
    private Decision decision;
}
