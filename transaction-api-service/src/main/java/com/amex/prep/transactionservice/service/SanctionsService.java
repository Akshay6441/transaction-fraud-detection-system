package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.SanctionsRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.SanctionEntry;
import com.amex.prep.transactionservice.repository.SanctionRepository;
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
public class SanctionsService {

    /** Every payment is compared with the whole list, so it is kept small. */
    private static final int MAX_ENTRIES = 5000;

    private final SanctionRepository repository;
    private final AuditService audit;

    public List<SanctionEntry> list() {
        return repository.findAll(Sort.by("name"));
    }

    /** Adds the names that are not listed yet and returns how many were added. */
    @Transactional
    public int add(SanctionsRequest request, String user) {
        List<String> names = request.getNames().stream()
                .map(n -> n.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT))
                .distinct()
                .filter(n -> !repository.existsByName(n))
                .toList();
        if (repository.count() + names.size() > MAX_ENTRIES) {
            throw new ApiException(HttpStatus.CONFLICT, "The list can hold at most " + MAX_ENTRIES + " names");
        }
        repository.saveAll(names.stream()
                .map(n -> new SanctionEntry(null, n, request.getSource().trim(), user, Instant.now()))
                .toList());
        audit.record(user, "SANCTIONS_ADDED", request.getSource(), names.size() + " names");
        return names.size();
    }

    @Transactional
    public void remove(Long id, String user) {
        SanctionEntry entry = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Entry not found"));
        repository.delete(entry);
        audit.record(user, "SANCTIONS_REMOVED", entry.getName(), entry.getSource());
    }
}
