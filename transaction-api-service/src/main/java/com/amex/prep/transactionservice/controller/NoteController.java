package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.NoteRequest;
import com.amex.prep.transactionservice.model.CaseNote;
import com.amex.prep.transactionservice.service.NoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions/{id}/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;

    @GetMapping
    public List<CaseNote> list(@PathVariable("id") String id) {
        return noteService.list(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CaseNote add(@PathVariable("id") String id, @Valid @RequestBody NoteRequest request,
                        Principal principal) {
        return noteService.add(id, request.getNote(), principal.getName());
    }
}
