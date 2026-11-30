package com.amex.prep.transactionservice.dto;

import com.amex.prep.transactionservice.model.Alert;

import java.util.List;

public record AlertsResponse(long open, List<Alert> items) {
}
