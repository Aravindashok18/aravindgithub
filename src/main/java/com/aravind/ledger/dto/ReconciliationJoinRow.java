package com.aravind.ledger.dto;

import java.math.BigDecimal;

public class ReconciliationJoinRow {

    private final Long transferId;
    private final BigDecimal ledgerAmount;
    private final BigDecimal statementAmount;

    public ReconciliationJoinRow(Long transferId, BigDecimal ledgerAmount, BigDecimal statementAmount) {
        this.transferId = transferId;
        this.ledgerAmount = ledgerAmount;
        this.statementAmount = statementAmount;
    }

    public Long getTransferId() {
        return transferId;
    }

    public BigDecimal getLedgerAmount() {
        return ledgerAmount;
    }

    public BigDecimal getStatementAmount() {
        return statementAmount;
    }
}
