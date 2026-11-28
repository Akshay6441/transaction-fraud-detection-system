package com.amex.prep.transactionservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

@Data
public class TransactionRequest {

    @Size(max = 255)
    @NotBlank(message = "cardHolderName is required")
    private String cardHolderName;

    @Size(max = 255)
    @NotBlank(message = "merchantName is required")
    private String merchantName;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than 0")
    @Digits(integer = 15, fraction = 2, message = "amount can have at most 15 digits and 2 decimal places")
    private BigDecimal amount;

    @NotBlank(message = "currency is required")
    @Pattern(regexp = "[A-Z]{3}", message = "currency must be a 3-letter code such as INR")
    private String currency;

    /** Optional model inputs. When present, must be exactly Time and V1-V28. */
    private Map<String, Double> features;

    @JsonIgnore
    @AssertTrue(message = "features must contain exactly Time and V1 to V28, all numbers")
    public boolean isFeaturesValid() {
        if (features == null) {
            return true;
        }
        Set<String> expected = new HashSet<>();
        expected.add("Time");
        IntStream.rangeClosed(1, 28).forEach(i -> expected.add("V" + i));
        return features.keySet().equals(expected) && features.values().stream().allMatch(Objects::nonNull);
    }
}
