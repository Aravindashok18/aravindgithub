package com.aravind.ledger.service;

import com.aravind.ledger.dto.ReconciliationJoinRow;
import com.aravind.ledger.entity.*;
import com.aravind.ledger.repository.ExternalStatementRecordRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.ReconciliationRunRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @Mock
    private ExternalStatementRecordRepository statementRepository;

    @Mock
    private ReconciliationRunRepository reconciliationRunRepository;

    @InjectMocks
    private ReconciliationService reconciliationService;

    @Test
    void naiveStrategy_allRecordsMatch_noBreaks() {
        LedgerEntry entry = new LedgerEntry(1L, 100L, EntryType.CREDIT, new BigDecimal("50.00"), new BigDecimal("50.00"));
        when(ledgerEntryRepository.findAllCreditEntries()).thenReturn(List.of(entry));
        when(statementRepository.findByReferenceId(100L))
                .thenReturn(Optional.of(new ExternalStatementRecord(100L, new BigDecimal("50.00"), java.time.LocalDate.now())));
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.NAIVE);

        assertThat(run.getTotalLedgerRecords()).isEqualTo(1);
        assertThat(run.getMatchedRecords()).isEqualTo(1);
        assertThat(run.getBreakCount()).isZero();
        assertThat(run.getStatus()).isEqualTo(ReconciliationStatus.COMPLETED);
    }

    @Test
    void naiveStrategy_amountMismatch_recordedAsBreak() {
        LedgerEntry entry = new LedgerEntry(1L, 100L, EntryType.CREDIT, new BigDecimal("50.00"), new BigDecimal("50.00"));
        when(ledgerEntryRepository.findAllCreditEntries()).thenReturn(List.of(entry));
        when(statementRepository.findByReferenceId(100L))
                .thenReturn(Optional.of(new ExternalStatementRecord(100L, new BigDecimal("45.00"), java.time.LocalDate.now())));
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.NAIVE);

        assertThat(run.getBreakCount()).isEqualTo(1);
        assertThat(run.getStatus()).isEqualTo(ReconciliationStatus.COMPLETED_WITH_BREAKS);
    }

    @Test
    void naiveStrategy_missingStatementRecord_recordedAsBreak() {
        LedgerEntry entry = new LedgerEntry(1L, 100L, EntryType.CREDIT, new BigDecimal("50.00"), new BigDecimal("50.00"));
        when(ledgerEntryRepository.findAllCreditEntries()).thenReturn(List.of(entry));
        when(statementRepository.findByReferenceId(100L)).thenReturn(Optional.empty());
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.NAIVE);

        assertThat(run.getBreakCount()).isEqualTo(1);
    }

    @Test
    void indexedJoinStrategy_allRecordsMatch_noBreaks() {
        ReconciliationJoinRow row = new ReconciliationJoinRow(100L, new BigDecimal("50.00"), new BigDecimal("50.00"));
        when(ledgerEntryRepository.findMatchedIndexedJoin()).thenReturn(List.of(row));
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.INDEXED_JOIN);

        assertThat(run.getTotalLedgerRecords()).isEqualTo(1);
        assertThat(run.getMatchedRecords()).isEqualTo(1);
        assertThat(run.getBreakCount()).isZero();
    }

    @Test
    void indexedJoinStrategy_missingStatementRecord_leftJoinNullRecordedAsBreak() {
        ReconciliationJoinRow row = new ReconciliationJoinRow(100L, new BigDecimal("50.00"), null);
        when(ledgerEntryRepository.findMatchedIndexedJoin()).thenReturn(List.of(row));
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.INDEXED_JOIN);

        assertThat(run.getBreakCount()).isEqualTo(1);
        assertThat(run.getStatus()).isEqualTo(ReconciliationStatus.COMPLETED_WITH_BREAKS);
    }

    @Test
    void indexedJoinStrategy_amountMismatch_recordedAsBreak() {
        ReconciliationJoinRow row = new ReconciliationJoinRow(100L, new BigDecimal("50.00"), new BigDecimal("40.00"));
        when(ledgerEntryRepository.findMatchedIndexedJoin()).thenReturn(List.of(row));
        when(reconciliationRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReconciliationRun run = reconciliationService.runReconciliation(ReconciliationStrategy.INDEXED_JOIN);

        assertThat(run.getBreakCount()).isEqualTo(1);
    }

    @Test
    void runReconciliation_persistsRunViaRepository() {
        when(ledgerEntryRepository.findMatchedIndexedJoin()).thenReturn(List.of());
        ArgumentCaptor<ReconciliationRun> captor = ArgumentCaptor.forClass(ReconciliationRun.class);
        when(reconciliationRunRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        reconciliationService.runReconciliation(ReconciliationStrategy.INDEXED_JOIN);

        assertThat(captor.getValue().getTotalLedgerRecords()).isZero();
    }

    @Test
    void getRun_found_returnsRun() {
        ReconciliationRun run = new ReconciliationRun(10, 10, 0, 5, ReconciliationStatus.COMPLETED);
        when(reconciliationRunRepository.findById(1L)).thenReturn(Optional.of(run));

        assertThat(reconciliationService.getRun(1L)).isSameAs(run);
    }

    @Test
    void getRun_notFound_throws() {
        when(reconciliationRunRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reconciliationService.getRun(99L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void listRuns_returnsAllFromRepository() {
        when(reconciliationRunRepository.findAll()).thenReturn(List.of(
                new ReconciliationRun(1, 1, 0, 1, ReconciliationStatus.COMPLETED),
                new ReconciliationRun(2, 1, 1, 2, ReconciliationStatus.COMPLETED_WITH_BREAKS)));

        assertThat(reconciliationService.listRuns()).hasSize(2);
    }
}
