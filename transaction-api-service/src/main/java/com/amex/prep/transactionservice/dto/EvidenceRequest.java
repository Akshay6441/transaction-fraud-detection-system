package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EvidenceRequest {

    @NotBlank(message = "File name is required")
    @Size(max = 100, message = "File name can have at most 100 characters")
    private String fileName;

    @NotBlank(message = "File is empty")
    @Size(max = 2_800_000, message = "File can be at most 2 MB")
    private String contentBase64;
}
