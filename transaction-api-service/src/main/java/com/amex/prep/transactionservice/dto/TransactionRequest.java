package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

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
    @Pattern(regexp = "INR", message = "only INR is supported because rule limits are in rupees")
    private String currency;

    /** Stable customer identifier; defaults to the cardholder name. */
    @Size(max = 255)
    private String customerId;

    @Pattern(regexp = "GROCERY|FOOD|FASHION|OTHER|TRAVEL|ELECTRONICS|GAMBLING|CRYPTO",
            message = "unknown merchantCategory")
    private String merchantCategory;

    @Size(max = 255)
    private String deviceId;

    @Pattern(regexp = "[A-Z]{2}", message = "country must be a 2-letter code such as IN")
    private String country;

    @Email(message = "email is not valid")
    @Size(max = 255)
    private String email;

    @Pattern(regexp = "\\+?[0-9]{6,15}", message = "phone must be 6 to 15 digits, optionally starting with +")
    private String phone;

    @Pattern(regexp = "[0-9a-fA-F:.]{3,45}", message = "ipAddress is not valid")
    private String ipAddress;
}
