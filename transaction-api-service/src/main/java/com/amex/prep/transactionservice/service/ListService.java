package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.ListEntryRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.ListEntry;
import com.amex.prep.transactionservice.repository.ListEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ListService {

    private final ListEntryRepository repository;
    private final AuditService audit;

    public List<ListEntry> list() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional
    public ListEntry add(ListEntryRequest request, String user) {
        String value = request.getValue().trim().toLowerCase(Locale.ROOT);
        if (repository.existsBySubjectTypeAndSubjectValue(request.getSubjectType(), value)) {
            throw new ApiException(HttpStatus.CONFLICT, "That value is already on a list. Remove it first");
        }
        ListEntry saved = repository.save(new ListEntry(null, request.getListType(),
                request.getSubjectType(), value, request.getReason(), user, Instant.now()));
        audit.record(user, "LIST_ADDED", value, saved.getListType() + " " + saved.getSubjectType());
        return saved;
    }

    @Transactional
    public void remove(Long id, String user) {
        ListEntry entry = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "List entry not found"));
        repository.delete(entry);
        audit.record(user, "LIST_REMOVED", entry.getSubjectValue(),
                entry.getListType() + " " + entry.getSubjectType());
    }
}
