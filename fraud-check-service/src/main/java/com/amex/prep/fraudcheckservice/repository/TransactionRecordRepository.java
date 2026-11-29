package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.TransactionRecord;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, String> {

    long countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanEqualAndIdNot(
            String customerId, Instant from, Instant to, String id);

    long countByCustomerIdAndStatusAndIdNot(String customerId, TransactionStatus status, String id);

    boolean existsByCustomerIdAndDeviceIdAndStatusAndIdNot(
            String customerId, String deviceId, TransactionStatus status, String id);

    @Query("select avg(t.amount) from TransactionRecord t "
            + "where t.customerId = :customerId and t.status = :status and t.id <> :id")
    Double averageAmount(@Param("customerId") String customerId,
                         @Param("status") TransactionStatus status,
                         @Param("id") String id);
}
