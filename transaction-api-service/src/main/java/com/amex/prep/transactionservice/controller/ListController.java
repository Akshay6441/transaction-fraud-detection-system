package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.ListEntryRequest;
import com.amex.prep.transactionservice.model.ListEntry;
import com.amex.prep.transactionservice.service.ListService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/lists")
@RequiredArgsConstructor
public class ListController {

    private final ListService listService;

    @GetMapping
    public List<ListEntry> list() {
        return listService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ListEntry add(@Valid @RequestBody ListEntryRequest request, Principal principal) {
        return listService.add(request, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable("id") Long id, Principal principal) {
        listService.remove(id, principal.getName());
    }
}
