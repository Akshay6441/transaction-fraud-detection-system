package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.PageResponse;
import com.amex.prep.transactionservice.model.AuditEntry;
import com.amex.prep.transactionservice.repository.AuditRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Append-only record of who did what. The API offers no way to edit or delete entries. */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditRepository repository;

    public void record(String actor, String action, String target, String detail) {
        repository.save(new AuditEntry(null, Instant.now(), cut(actor, 255), action,
                cut(target, 255), cut(detail, 1000)));
    }

    public PageResponse<AuditEntry> list(int page, int size) {
        Page<AuditEntry> result = repository.findAll(PageRequest.of(
                Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "id")));
        return new PageResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
