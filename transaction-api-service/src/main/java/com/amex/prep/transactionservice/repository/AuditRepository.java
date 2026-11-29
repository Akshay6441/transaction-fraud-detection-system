package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditEntry, Long> {
}
