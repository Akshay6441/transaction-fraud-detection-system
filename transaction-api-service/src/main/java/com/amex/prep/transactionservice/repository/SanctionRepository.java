package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.SanctionEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SanctionRepository extends JpaRepository<SanctionEntry, Long> {

    boolean existsByName(String name);
}
