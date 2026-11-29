package com.amex.prep.transactionservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "case_notes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CaseNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String transactionId;

    @Column(nullable = false, length = 50)
    private String author;

    @Column(nullable = false, length = 1000)
    private String note;

    @Column(nullable = false)
    private Instant createdAt;
}
