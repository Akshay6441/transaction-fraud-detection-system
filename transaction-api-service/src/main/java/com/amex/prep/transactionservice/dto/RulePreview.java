package com.amex.prep.transactionservice.dto;

/** How many recent payments one rule would flag at its current and at a proposed limit. */
public record RulePreview(int days, int examined, int currentFlagged, int proposedFlagged) {
}
