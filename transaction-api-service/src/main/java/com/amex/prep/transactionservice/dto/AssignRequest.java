package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** A missing or empty username removes the assignment. */
@Data
public class AssignRequest {

    @Size(max = 50)
    private String username;
}
