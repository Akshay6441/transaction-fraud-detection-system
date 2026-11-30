package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.dto.EvidenceInfo;
import com.amex.prep.transactionservice.model.Evidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

    /** Lists files without loading their content. */
    @Query("select new com.amex.prep.transactionservice.dto.EvidenceInfo(e.id, e.fileName, "
            + "e.contentType, e.sizeBytes, e.uploadedBy, e.uploadedAt) "
            + "from Evidence e where e.transactionId = :transactionId order by e.id")
    List<EvidenceInfo> info(@Param("transactionId") String transactionId);

    long countByTransactionId(String transactionId);

    Optional<Evidence> findByIdAndTransactionId(Long id, String transactionId);
}
