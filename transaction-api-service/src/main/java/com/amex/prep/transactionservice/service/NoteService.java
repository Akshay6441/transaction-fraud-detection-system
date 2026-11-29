package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.exception.TransactionNotFoundException;
import com.amex.prep.transactionservice.model.CaseNote;
import com.amex.prep.transactionservice.repository.CaseNoteRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Notes can be added but not edited or deleted, so the case history stays trustworthy. */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final CaseNoteRepository notes;
    private final TransactionRepository transactions;

    public List<CaseNote> list(String transactionId) {
        requireCase(transactionId);
        return notes.findByTransactionIdOrderByIdAsc(transactionId);
    }

    public CaseNote add(String transactionId, String text, String author) {
        requireCase(transactionId);
        return notes.save(new CaseNote(null, transactionId, author, text.trim(), Instant.now()));
    }

    private void requireCase(String id) {
        if (!transactions.existsById(id)) {
            throw new TransactionNotFoundException(id);
        }
    }
}
