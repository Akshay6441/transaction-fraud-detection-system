package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChangePasswordRequest {

    @NotBlank(message = "Current password is required")
    private String currentPassword;

    @NotNull(message = "New password is required")
    @Size(min = 8, max = 72, message = "Password needs 8 to 72 characters")
    private String newPassword;
}
