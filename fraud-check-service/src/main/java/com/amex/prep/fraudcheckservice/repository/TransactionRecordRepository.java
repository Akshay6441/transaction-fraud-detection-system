package com.amex.prep.fraudcheckservice.repository;

import org.springframework.data.jpa.repository.Modifying;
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

    /** Counts other customers who used any of the same details. Pass "" for a missing one. */
    @Query("select count(distinct t.customerId) from TransactionRecord t "
            + "where t.customerId <> :customer and (t.deviceId = :device or t.email = :email "
            + "or t.phone = :phone or t.ipAddress = :ip)")
    long otherCustomersSharing(@Param("customer") String customer, @Param("device") String device,
                               @Param("email") String email, @Param("phone") String phone,
                               @Param("ip") String ip);

    /** Writes a decision only while the payment is still pending, so the first one wins. */
    @Modifying
    @Query("update TransactionRecord t set t.status = :status, t.riskScore = :riskScore, "
            + "t.decisionSource = :source, t.decisionReason = :reason, "
            + "t.decisionDetails = :details, t.scoredAt = :scoredAt "
            + "where t.id = :id and t.status = :expected")
    int applyDecision(@Param("id") String id,
                      @Param("expected") TransactionStatus expected,
                      @Param("status") TransactionStatus status,
                      @Param("riskScore") Double riskScore,
                      @Param("source") String source,
                      @Param("reason") String reason,
                      @Param("details") String details,
                      @Param("scoredAt") Instant scoredAt);

    @Query("select avg(t.amount) from TransactionRecord t "
            + "where t.customerId = :customerId and t.status = :status and t.id <> :id")
    Double averageAmount(@Param("customerId") String customerId,
                         @Param("status") TransactionStatus status,
                         @Param("id") String id);
}
