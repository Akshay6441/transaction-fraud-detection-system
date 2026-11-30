package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.SanctionEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SanctionRepository extends JpaRepository<SanctionEntry, Long> {
}
