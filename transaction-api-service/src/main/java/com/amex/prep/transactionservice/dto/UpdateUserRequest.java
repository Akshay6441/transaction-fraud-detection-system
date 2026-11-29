package com.amex.prep.transactionservice.dto;

import com.amex.prep.transactionservice.model.Role;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Only the fields that are present are changed. */
@Data
public class UpdateUserRequest {

    private Boolean enabled;

    private Role role;

    @Size(min = 8, max = 72, message = "Password needs 8 to 72 characters")
    private String password;
}
