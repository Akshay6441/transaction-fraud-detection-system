package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRuleRepository extends JpaRepository<FraudRule, String> {
}
