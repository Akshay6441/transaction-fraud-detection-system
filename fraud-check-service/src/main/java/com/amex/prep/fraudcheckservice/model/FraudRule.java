package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** Read-only view of the rules managed by the transaction API. */
@Entity
@Table(name = "fraud_rules")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FraudRule {

    @Id
    private String code;

    private boolean enabled;

    private BigDecimal threshold;
}
