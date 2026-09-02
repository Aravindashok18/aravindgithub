package com.aravind.ledger.exception;

public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException(Long accountId) {
        super("Account " + accountId + " has insufficient balance for this transfer");
    }
}
