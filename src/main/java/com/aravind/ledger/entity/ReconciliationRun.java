package com.aravind.ledger.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "reconciliation_runs")
public class ReconciliationRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int totalLedgerRecords;

    @Column(nullable = false)
    private int matchedRecords;

    @Column(nullable = false)
    private int breakCount;

    @Column(nullable = false)
    private long durationMs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReconciliationStatus status;

    @Column(nullable = false, updatable = false)
    private Instant startedAt = Instant.now();

    protected ReconciliationRun() {
    }

    public ReconciliationRun(int totalLedgerRecords, int matchedRecords, int breakCount,
                              long durationMs, ReconciliationStatus status) {
        this.totalLedgerRecords = totalLedgerRecords;
        this.matchedRecords = matchedRecords;
        this.breakCount = breakCount;
        this.durationMs = durationMs;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public int getTotalLedgerRecords() {
        return totalLedgerRecords;
    }

    public int getMatchedRecords() {
        return matchedRecords;
    }

    public int getBreakCount() {
        return breakCount;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public ReconciliationStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }
}
