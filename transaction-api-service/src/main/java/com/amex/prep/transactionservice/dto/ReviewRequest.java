package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

    @Size(max = 500, message = "note can have at most 500 characters")
    private String note;
}
