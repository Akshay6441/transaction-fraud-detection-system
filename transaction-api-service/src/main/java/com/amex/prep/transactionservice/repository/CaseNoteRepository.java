package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.CaseNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseNoteRepository extends JpaRepository<CaseNote, Long> {

    List<CaseNote> findByTransactionIdOrderByIdAsc(String transactionId);
}
