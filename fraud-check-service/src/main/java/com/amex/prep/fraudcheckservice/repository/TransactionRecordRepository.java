package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, String> {
}
