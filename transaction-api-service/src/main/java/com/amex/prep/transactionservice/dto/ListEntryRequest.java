package com.amex.prep.transactionservice.dto;

import com.amex.prep.transactionservice.model.ListEntry;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ListEntryRequest {

    @NotNull(message = "List type is required")
    private ListEntry.ListType listType;

    @NotNull(message = "Subject type is required")
    private ListEntry.SubjectType subjectType;

    @NotBlank(message = "Value is required")
    @Size(max = 100, message = "Value can have at most 100 characters")
    private String value;

    @Size(max = 500, message = "Reason can have at most 500 characters")
    private String reason;
}
