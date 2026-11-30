package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.CustomRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CustomRuleRepository extends JpaRepository<CustomRule, Long> {

    List<CustomRule> findByEnabledTrue();
}
