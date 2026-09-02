package com.aravind.ledger.service;

import com.aravind.ledger.dto.StatementSummaryResponse;
import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.repository.LedgerEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class StatementService {

    private final LedgerEntryRepository ledgerEntryRepository;
    private final AccountService accountService;

    public StatementService(LedgerEntryRepository ledgerEntryRepository, AccountService accountService) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.accountService = accountService;
    }

    public Page<LedgerEntry> getStatement(Long accountId, Instant from, Instant to, Pageable pageable) {
        accountService.getAccount(accountId); // 404s if the account doesn't exist
        return ledgerEntryRepository.findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(
                accountId, from, to, pageable);
    }

    public StatementSummaryResponse getSummary(Long accountId, Instant from, Instant to) {
        accountService.getAccount(accountId);
        BigDecimal debits = ledgerEntryRepository
                .sumByAccountAndTypeAndRange(accountId, EntryType.DEBIT, from, to)
                .orElse(BigDecimal.ZERO);
        BigDecimal credits = ledgerEntryRepository
                .sumByAccountAndTypeAndRange(accountId, EntryType.CREDIT, from, to)
                .orElse(BigDecimal.ZERO);
        return new StatementSummaryResponse(accountId, from, to, debits, credits);
    }
}
