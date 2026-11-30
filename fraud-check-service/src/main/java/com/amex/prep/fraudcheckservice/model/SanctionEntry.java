package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Read-only view of the screening list managed by the transaction API. */
@Entity
@Table(name = "sanctions_entries")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SanctionEntry {

    @Id
    private Long id;

    private String name;
}
