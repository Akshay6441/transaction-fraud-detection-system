package com.amex.prep.fraudcheckservice.repository;

import com.amex.prep.fraudcheckservice.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {
}
