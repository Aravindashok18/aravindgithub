package com.aravind.ledger.entity;

public enum ReconciliationStrategy {
    /** One SELECT per ledger row against the external statement table (N+1). */
    NAIVE,
    /** A single indexed join between ledger entries and the statement table. */
    INDEXED_JOIN
}
