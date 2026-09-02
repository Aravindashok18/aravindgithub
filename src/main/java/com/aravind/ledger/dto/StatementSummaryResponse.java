package com.aravind.ledger.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class StatementSummaryResponse {

    private final Long accountId;
    private final Instant from;
    private final Instant to;
    private final BigDecimal totalDebits;
    private final BigDecimal totalCredits;

    public StatementSummaryResponse(Long accountId, Instant from, Instant to,
                                     BigDecimal totalDebits, BigDecimal totalCredits) {
        this.accountId = accountId;
        this.from = from;
        this.to = to;
        this.totalDebits = totalDebits;
        this.totalCredits = totalCredits;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Instant getFrom() {
        return from;
    }

    public Instant getTo() {
        return to;
    }

    public BigDecimal getTotalDebits() {
        return totalDebits;
    }

    public BigDecimal getTotalCredits() {
        return totalCredits;
    }
}
