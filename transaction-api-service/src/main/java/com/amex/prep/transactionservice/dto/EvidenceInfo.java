package com.amex.prep.transactionservice.dto;

import java.time.Instant;

public record EvidenceInfo(Long id, String fileName, String contentType, int sizeBytes,
                           String uploadedBy, Instant uploadedAt) {
}
