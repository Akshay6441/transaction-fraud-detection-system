package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.ListEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ListEntryRepository extends JpaRepository<ListEntry, Long> {

    List<ListEntry> findBySubjectValueIn(Collection<String> values);
}
