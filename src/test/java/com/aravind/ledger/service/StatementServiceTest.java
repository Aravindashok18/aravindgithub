package com.aravind.ledger.service;

import com.aravind.ledger.dto.StatementSummaryResponse;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.repository.LedgerEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatementServiceTest {

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private AccountService accountService;

    @InjectMocks
    private StatementService statementService;

    @Test
    void getStatement_accountExists_returnsPageFromRepository() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-01-31T00:00:00Z");
        Pageable pageable = PageRequest.of(0, 20);
        LedgerEntry entry = new LedgerEntry(1L, 10L, EntryType.CREDIT, BigDecimal.TEN, BigDecimal.TEN);
        Page<LedgerEntry> page = new PageImpl<>(List.of(entry));

        when(accountService.getAccount(1L)).thenReturn(new Account("ACC-1", "Owner", BigDecimal.ZERO));
        when(ledgerEntryRepository.findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(1L, from, to, pageable))
                .thenReturn(page);

        Page<LedgerEntry> result = statementService.getStatement(1L, from, to, pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getStatement_accountMissing_propagatesNotFound() {
        Instant from = Instant.now().minusSeconds(3600);
        Instant to = Instant.now();
        when(accountService.getAccount(99L)).thenThrow(new com.aravind.ledger.exception.AccountNotFoundException(99L));

        assertThatThrownBy(() -> statementService.getStatement(99L, from, to, PageRequest.of(0, 10)))
                .isInstanceOf(com.aravind.ledger.exception.AccountNotFoundException.class);
    }

    @Test
    void getSummary_sumsDebitsAndCreditsSeparately() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-01-31T00:00:00Z");

        when(accountService.getAccount(1L)).thenReturn(new Account("ACC-1", "Owner", BigDecimal.ZERO));
        when(ledgerEntryRepository.sumByAccountAndTypeAndRange(1L, EntryType.DEBIT, from, to))
                .thenReturn(Optional.of(new BigDecimal("150.00")));
        when(ledgerEntryRepository.sumByAccountAndTypeAndRange(1L, EntryType.CREDIT, from, to))
                .thenReturn(Optional.of(new BigDecimal("300.00")));

        StatementSummaryResponse summary = statementService.getSummary(1L, from, to);

        assertThat(summary.getTotalDebits()).isEqualByComparingTo("150.00");
        assertThat(summary.getTotalCredits()).isEqualByComparingTo("300.00");
    }

    @Test
    void getSummary_noEntriesInRange_returnsZeroTotals() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-01-31T00:00:00Z");

        when(accountService.getAccount(1L)).thenReturn(new Account("ACC-1", "Owner", BigDecimal.ZERO));
        when(ledgerEntryRepository.sumByAccountAndTypeAndRange(1L, EntryType.DEBIT, from, to))
                .thenReturn(Optional.empty());
        when(ledgerEntryRepository.sumByAccountAndTypeAndRange(1L, EntryType.CREDIT, from, to))
                .thenReturn(Optional.empty());

        StatementSummaryResponse summary = statementService.getSummary(1L, from, to);

        assertThat(summary.getTotalDebits()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.getTotalCredits()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
