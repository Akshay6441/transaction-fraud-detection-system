package com.amex.prep.transactionservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "list_entries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"subject_type", "subject_value"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ListEntry {

    public enum ListType { ALLOW, BLOCK }

    public enum SubjectType { CUSTOMER, DEVICE, MERCHANT, EMAIL, PHONE, IP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ListType listType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubjectType subjectType;

    /** Stored in lower case; matching ignores case. */
    @Column(nullable = false, length = 100)
    private String subjectValue;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false, length = 50)
    private String createdBy;

    @Column(nullable = false)
    private Instant createdAt;
}
