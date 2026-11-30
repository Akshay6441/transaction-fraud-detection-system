package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.CustomRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomRuleRepository extends JpaRepository<CustomRule, Long> {
}
