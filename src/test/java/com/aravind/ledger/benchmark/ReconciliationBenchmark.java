package com.aravind.ledger.benchmark;

import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.ExternalStatementRecord;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.ReconciliationStrategy;
import com.aravind.ledger.repository.ExternalStatementRecordRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.ReconciliationRunRepository;
import com.aravind.ledger.service.ReconciliationService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Not part of the regular {@code mvn test} correctness suite -- this seeds a
 * realistic 10,000-row batch and times the two reconciliation strategies
 * against each other, printing real numbers instead of assuming them.
 * Run explicitly with:
 *   mvn test -DexcludedGroups= -Dtest=ReconciliationBenchmark
 */
@Tag("benchmark")
@SpringBootTest
class ReconciliationBenchmark {

    private static final int ROW_COUNT = 10_000;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private ExternalStatementRecordRepository statementRepository;

    @Autowired
    private ReconciliationRunRepository reconciliationRunRepository;

    @Autowired
    private ReconciliationService reconciliationService;

    @BeforeAll
    static void announce() {
        System.out.println("=== Reconciliation benchmark: " + ROW_COUNT + " ledger rows ===");
    }

    @Test
    @Transactional
    void naiveVersusIndexedJoin_printsRealTimings() {
        seedData();

        long naiveMs = time(() -> reconciliationService.runReconciliation(ReconciliationStrategy.NAIVE));
        long indexedMs = time(() -> reconciliationService.runReconciliation(ReconciliationStrategy.INDEXED_JOIN));

        System.out.printf("Naive (N+1 per-row lookup):   %d ms%n", naiveMs);
        System.out.printf("Indexed single join:          %d ms%n", indexedMs);
        System.out.printf("Speedup:                       %.1fx%n", naiveMs / (double) Math.max(indexedMs, 1));

        List<ReconciliationRun> runs = reconciliationRunRepository.findAll();
        assertThat(runs).allMatch(r -> r.getTotalLedgerRecords() == ROW_COUNT);
        assertThat(indexedMs).isLessThan(naiveMs);
    }

    private long time(Runnable action) {
        long start = System.nanoTime();
        action.run();
        return (System.nanoTime() - start) / 1_000_000;
    }

    private void seedData() {
        List<LedgerEntry> entries = new ArrayList<>(ROW_COUNT);
        List<ExternalStatementRecord> statements = new ArrayList<>(ROW_COUNT);
        for (long transferId = 1; transferId <= ROW_COUNT; transferId++) {
            BigDecimal amount = BigDecimal.valueOf(10 + (transferId % 500));
            entries.add(new LedgerEntry(1L, transferId, EntryType.CREDIT, amount, amount));
            statements.add(new ExternalStatementRecord(transferId, amount, LocalDate.now()));
        }
        ledgerEntryRepository.saveAll(entries);
        statementRepository.saveAll(statements);
    }
}
