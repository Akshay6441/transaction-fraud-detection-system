package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.ListEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ListEntryRepository extends JpaRepository<ListEntry, Long> {

    boolean existsBySubjectTypeAndSubjectValue(ListEntry.SubjectType type, String value);
}
