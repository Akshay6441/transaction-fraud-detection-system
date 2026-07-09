package com.amex.prep.fraudcheckservice.model;

/**
 * Mirrors the enum in transaction-api-service. In a larger system these two
 * services would share a small "common" library (or agree on the contract via
 * an event schema registry) rather than duplicating this — worth mentioning
 * in an interview as a known trade-off of this simplified setup.
 */
public enum TransactionStatus {
    PENDING,
    APPROVED,
    FLAGGED_FOR_REVIEW,
    REJECTED
}
