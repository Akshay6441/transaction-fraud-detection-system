package com.amex.prep.fraudcheckservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Read-only view of the allow and block lists managed by the transaction API. */
@Entity
@Table(name = "list_entries")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ListEntry {

    @Id
    private Long id;

    private String listType;

    private String subjectType;

    private String subjectValue;
}
