package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class SanctionsRequest {

    @NotEmpty(message = "Add at least one name")
    @Size(max = 500, message = "At most 500 names at a time")
    private List<@NotBlank @Size(max = 100, message = "A name can have at most 100 characters") String> names;

    @NotBlank(message = "Source is required")
    @Size(max = 100)
    private String source;
}
