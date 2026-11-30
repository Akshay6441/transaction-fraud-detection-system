package com.amex.prep.transactionservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CustomRuleRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 60, message = "Name can have at most 60 characters")
    private String name;

    @NotNull(message = "Action is required")
    @Pattern(regexp = "REVIEW|REJECT", message = "Action must be REVIEW or REJECT")
    private String action;

    @NotEmpty(message = "Add at least one condition")
    @Size(max = 5, message = "A rule can have at most 5 conditions")
    private List<@Valid @NotNull Condition> conditions;

    public record Condition(
            @NotBlank(message = "Field is required") String field,
            @NotBlank(message = "Operator is required") String operator,
            @NotBlank(message = "Value is required")
            @Size(max = 100, message = "Value can have at most 100 characters") String value) {
    }
}
