package com.aravind.ledger.dto;

import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.AccountStatus;

import java.math.BigDecimal;
import java.time.Instant;

public class AccountResponse {

    private final Long id;
    private final String accountNumber;
    private final String ownerName;
    private final BigDecimal balance;
    private final AccountStatus status;
    private final Instant createdAt;

    public AccountResponse(Account account) {
        this.id = account.getId();
        this.accountNumber = account.getAccountNumber();
        this.ownerName = account.getOwnerName();
        this.balance = account.getBalance();
        this.status = account.getStatus();
        this.createdAt = account.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
