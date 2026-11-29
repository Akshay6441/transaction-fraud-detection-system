package com.amex.prep.transactionservice.dto;

import com.amex.prep.transactionservice.model.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateUserRequest {

    @NotNull(message = "Username is required")
    @Pattern(regexp = "[a-z0-9._-]{3,50}",
            message = "Username needs 3-50 lowercase letters, digits, dots, dashes or underscores")
    private String username;

    @NotNull(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password needs 8 to 72 characters")
    private String password;

    @NotNull(message = "Role is required")
    private Role role;
}
