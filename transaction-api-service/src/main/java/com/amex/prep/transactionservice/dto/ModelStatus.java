package com.amex.prep.transactionservice.dto;

import java.util.Map;

/** model is null when the model service cannot be reached. */
public record ModelStatus(long fraudExamples, long genuineExamples, Map<String, Object> model) {
}
