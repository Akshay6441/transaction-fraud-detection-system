package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findTop50ByAcknowledgedAtIsNullOrderByIdDesc();

    List<Alert> findTop50ByOrderByIdDesc();

    long countByAcknowledgedAtIsNull();

    @Transactional
    @Modifying
    @Query("update Alert a set a.acknowledgedBy = :user, a.acknowledgedAt = :at "
            + "where a.id = :id and a.acknowledgedAt is null")
    int acknowledge(@Param("id") Long id, @Param("user") String user, @Param("at") Instant at);

    @Transactional
    @Modifying
    @Query("update Alert a set a.acknowledgedBy = :user, a.acknowledgedAt = :at "
            + "where a.acknowledgedAt is null")
    int acknowledgeAll(@Param("user") String user, @Param("at") Instant at);
}
