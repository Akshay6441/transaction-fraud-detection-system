package com.amex.prep.transactionservice.exception;

import org.springframework.http.HttpStatus;

/** An expected failure that is reported to the caller with this status and message. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
