package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRuleRepository extends JpaRepository<FraudRule, String> {
}
