package com.aravind.ledger.service;

import com.aravind.ledger.dto.ReconciliationJoinRow;
import com.aravind.ledger.entity.*;
import com.aravind.ledger.repository.ExternalStatementRecordRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.ReconciliationRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Matches internal ledger credit entries against the external statement
 * feed. Supports two strategies over the same data so the cost of doing a
 * per-row lookup versus a single indexed join can be measured directly --
 * see {@link com.aravind.ledger.benchmark} for the timed comparison.
 */
@Service
public class ReconciliationService {

    private final LedgerEntryRepository ledgerEntryRepository;
    private final ExternalStatementRecordRepository statementRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;

    public ReconciliationService(LedgerEntryRepository ledgerEntryRepository,
                                  ExternalStatementRecordRepository statementRepository,
                                  ReconciliationRunRepository reconciliationRunRepository) {
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.statementRepository = statementRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
    }

    @Transactional
    public ReconciliationRun runReconciliation(ReconciliationStrategy strategy) {
        long start = System.nanoTime();
        int total;
        int matched;

        if (strategy == ReconciliationStrategy.NAIVE) {
            List<LedgerEntry> entries = ledgerEntryRepository.findAllCreditEntries();
            total = entries.size();
            matched = 0;
            for (LedgerEntry entry : entries) {
                Optional<ExternalStatementRecord> record = statementRepository.findByReferenceId(entry.getTransferId());
                if (record.isPresent() && record.get().getAmount().compareTo(entry.getAmount()) == 0) {
                    matched++;
                }
            }
        } else {
            List<ReconciliationJoinRow> rows = ledgerEntryRepository.findMatchedIndexedJoin();
            total = rows.size();
            matched = 0;
            for (ReconciliationJoinRow row : rows) {
                if (row.getStatementAmount() != null
                        && row.getLedgerAmount().compareTo(row.getStatementAmount()) == 0) {
                    matched++;
                }
            }
        }

        long durationMs = (System.nanoTime() - start) / 1_000_000;
        int breaks = total - matched;
        ReconciliationStatus status = breaks == 0 ? ReconciliationStatus.COMPLETED
                : ReconciliationStatus.COMPLETED_WITH_BREAKS;

        ReconciliationRun run = new ReconciliationRun(total, matched, breaks, durationMs, status);
        return reconciliationRunRepository.save(run);
    }

    @Transactional(readOnly = true)
    public ReconciliationRun getRun(Long id) {
        return reconciliationRunRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Reconciliation run not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<ReconciliationRun> listRuns() {
        return reconciliationRunRepository.findAll();
    }
}
