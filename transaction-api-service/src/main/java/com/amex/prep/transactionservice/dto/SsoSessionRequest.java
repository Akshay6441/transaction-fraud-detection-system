package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SsoSessionRequest {

    @NotBlank
    @Size(max = 100)
    private String ticket;

    @NotBlank
    @Size(max = 100)
    private String verifier;
}
