package com.aravind.ledger.dto;

import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.ReconciliationStatus;

import java.time.Instant;

public class ReconciliationRunResponse {

    private final Long id;
    private final int totalLedgerRecords;
    private final int matchedRecords;
    private final int breakCount;
    private final long durationMs;
    private final ReconciliationStatus status;
    private final Instant startedAt;

    public ReconciliationRunResponse(ReconciliationRun run) {
        this.id = run.getId();
        this.totalLedgerRecords = run.getTotalLedgerRecords();
        this.matchedRecords = run.getMatchedRecords();
        this.breakCount = run.getBreakCount();
        this.durationMs = run.getDurationMs();
        this.status = run.getStatus();
        this.startedAt = run.getStartedAt();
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
