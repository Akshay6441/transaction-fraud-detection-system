package com.amex.prep.transactionservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class NoteRequest {

    @NotBlank(message = "Note is required")
    @Size(max = 1000, message = "Note can have at most 1000 characters")
    private String note;
}
