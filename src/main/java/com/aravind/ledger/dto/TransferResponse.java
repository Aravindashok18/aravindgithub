package com.aravind.ledger.dto;

import com.aravind.ledger.entity.Transfer;
import com.aravind.ledger.entity.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

public class TransferResponse {

    private final Long id;
    private final Long fromAccountId;
    private final Long toAccountId;
    private final BigDecimal amount;
    private final String memo;
    private final TransferStatus status;
    private final Instant createdAt;

    public TransferResponse(Transfer transfer) {
        this.id = transfer.getId();
        this.fromAccountId = transfer.getFromAccountId();
        this.toAccountId = transfer.getToAccountId();
        this.amount = transfer.getAmount();
        this.memo = transfer.getMemo();
        this.status = transfer.getStatus();
        this.createdAt = transfer.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getFromAccountId() {
        return fromAccountId;
    }

    public Long getToAccountId() {
        return toAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getMemo() {
        return memo;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
