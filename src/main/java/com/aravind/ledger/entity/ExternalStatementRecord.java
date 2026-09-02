package com.aravind.ledger.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Simulates a row from an external bank/clearing-house statement feed
 * that the daily reconciliation job matches against internal ledger entries.
 */
@Entity
@Table(name = "external_statement_records", indexes = {
        @Index(name = "idx_stmt_reference_id", columnList = "referenceId")
})
public class ExternalStatementRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long referenceId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate statementDate;

    protected ExternalStatementRecord() {
    }

    public ExternalStatementRecord(Long referenceId, BigDecimal amount, LocalDate statementDate) {
        this.referenceId = referenceId;
        this.amount = amount;
        this.statementDate = statementDate;
    }

    public Long getId() {
        return id;
    }

    public Long getReferenceId() {
        return referenceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getStatementDate() {
        return statementDate;
    }
}
