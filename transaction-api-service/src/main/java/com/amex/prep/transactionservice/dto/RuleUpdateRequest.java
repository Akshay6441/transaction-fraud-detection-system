package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RuleUpdateRequest {

    @NotNull(message = "enabled is required")
    private Boolean enabled;

    @NotNull(message = "threshold is required")
    @DecimalMin(value = "0.01", message = "threshold must be above 0")
    @Digits(integer = 15, fraction = 2, message = "threshold can have at most 2 decimal places")
    private BigDecimal threshold;
}
