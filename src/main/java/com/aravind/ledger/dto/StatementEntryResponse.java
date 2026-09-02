package com.aravind.ledger.dto;

import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.LedgerEntry;

import java.math.BigDecimal;
import java.time.Instant;

public class StatementEntryResponse {

    private final Long id;
    private final Long transferId;
    private final EntryType type;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final Instant createdAt;

    public StatementEntryResponse(LedgerEntry entry) {
        this.id = entry.getId();
        this.transferId = entry.getTransferId();
        this.type = entry.getType();
        this.amount = entry.getAmount();
        this.balanceAfter = entry.getBalanceAfter();
        this.createdAt = entry.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getTransferId() {
        return transferId;
    }

    public EntryType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
