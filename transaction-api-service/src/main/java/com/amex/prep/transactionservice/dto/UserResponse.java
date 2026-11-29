package com.amex.prep.transactionservice.dto;

import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Role;

import java.time.Instant;

/** A user without the password hash. */
public record UserResponse(String username, Role role, boolean enabled, Instant createdAt,
                           String createdBy) {

    public static UserResponse of(AppUser user) {
        return new UserResponse(user.getUsername(), user.getRole(), user.isEnabled(),
                user.getCreatedAt(), user.getCreatedBy());
    }
}
