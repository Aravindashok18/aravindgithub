package com.aravind.ledger.repository;

import com.aravind.ledger.dto.ReconciliationJoinRow;
import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.LedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Page<LedgerEntry> findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long accountId, Instant from, Instant to, Pageable pageable);

    List<LedgerEntry> findByTransferId(Long transferId);

    /**
     * Naive reconciliation path: returns every credit entry for the run; the
     * caller then invokes {@link #findByTransferId(Long)} once per row, i.e.
     * N+1 round-trips to the database.
     */
    @Query("select e from LedgerEntry e where e.type = com.aravind.ledger.entity.EntryType.CREDIT")
    List<LedgerEntry> findAllCreditEntries();

    /**
     * Optimized reconciliation path: a single indexed join between ledger
     * entries and the external statement feed, matched on transferId = referenceId.
     */
    @Query("""
            select new com.aravind.ledger.dto.ReconciliationJoinRow(
                e.transferId, e.amount, s.amount)
            from LedgerEntry e
            left join ExternalStatementRecord s on s.referenceId = e.transferId
            where e.type = com.aravind.ledger.entity.EntryType.CREDIT
            """)
    List<ReconciliationJoinRow> findMatchedIndexedJoin();

    @Query("select sum(e.amount) from LedgerEntry e where e.accountId = :accountId "
            + "and e.type = :type and e.createdAt between :from and :to")
    Optional<BigDecimal> sumByAccountAndTypeAndRange(@Param("accountId") Long accountId,
                                                       @Param("type") EntryType type,
                                                       @Param("from") Instant from,
                                                       @Param("to") Instant to);
}
