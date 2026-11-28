package com.amex.prep.transactionservice.exception;

import com.amex.prep.transactionservice.model.TransactionStatus;

public class InvalidReviewStateException extends RuntimeException {
    public InvalidReviewStateException(String id, TransactionStatus status) {
        super("Transaction " + id + " cannot be reviewed because its status is " + status);
    }
}
