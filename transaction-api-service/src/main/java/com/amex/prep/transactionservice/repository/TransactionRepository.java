package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.Transaction;
import com.amex.prep.transactionservice.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, String>,
        JpaSpecificationExecutor<Transaction> {

    long countByStatus(TransactionStatus status);

    List<Transaction> findByCreatedAtGreaterThanEqual(Instant since);

    List<Transaction> findByStatusOrderByCreatedAtDesc(TransactionStatus status);

    List<Transaction> findTop5000ByOrderByCreatedAtDesc();

    List<Transaction> findTop5000ByReviewedByIsNotNullOrderByReviewedAtDesc();

    /** Changes only the assignee, so a decision made at the same moment is not overwritten. */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Transaction t set t.assignedTo = :assignee where t.id = :id")
    int assign(@Param("id") String id, @Param("assignee") String assignee);

    /**
     * Updates only if the status still matches, so two reviewers cannot both decide.
     * Returns the number of rows changed (0 or 1).
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Transaction t set t.status = :decision, t.reviewedAt = :reviewedAt, "
            + "t.reviewedBy = :reviewedBy, t.reviewNote = :note "
            + "where t.id = :id and t.status = :expected")
    int updateStatusIfCurrent(@Param("id") String id,
                              @Param("expected") TransactionStatus expected,
                              @Param("decision") TransactionStatus decision,
                              @Param("reviewedAt") Instant reviewedAt,
                              @Param("reviewedBy") String reviewedBy,
                              @Param("note") String note);
}
