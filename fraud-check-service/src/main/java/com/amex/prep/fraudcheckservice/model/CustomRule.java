package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Read-only view of the custom rules managed by the transaction API. */
@Entity
@Table(name = "custom_rules")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomRule {

    @Id
    private Long id;

    private String name;

    @Column(columnDefinition = "text")
    private String conditions;

    private String action;

    private boolean enabled;
}
