package com.aravind.ledger.demo;

import com.aravind.ledger.dto.ReconciliationJoinRow;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.entity.ExternalStatementRecord;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.Transfer;
import com.aravind.ledger.repository.AccountRepository;
import com.aravind.ledger.repository.ExternalStatementRecordRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.ReconciliationRunRepository;
import com.aravind.ledger.repository.TransferRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** In-memory versions of the project's Spring Data interfaces. Each call counts as one query. */
final class Repositories {

    private Repositories() { }

    static final class Accounts implements AccountRepository {
        @Override
        public Account save(Account a) {
            Db.queries++;
            Rows.setId(a, ++Db.accountSeq);
            Rows.setVersion(a, 0L);
            Db.tx().newAccounts.add(a);
            return a;
        }

        @Override
        public Optional<Account> findById(Long id) {
            return Optional.ofNullable(Db.loadAccount(id));
        }

        @Override
        public List<Account> findAll() {
            Db.queries++;
            return new ArrayList<>(Db.accounts.values());
        }

        @Override
        public long count() { return Db.accounts.size(); }

        @Override
        public Optional<Account> findByAccountNumber(String number) {
            Db.queries++;
            return Db.accounts.values().stream().filter(a -> a.getAccountNumber().equals(number)).findFirst();
        }

        @Override
        public boolean existsByAccountNumber(String number) {
            return findByAccountNumber(number).isPresent();
        }
    }

    static final class Transfers implements TransferRepository {
        @Override
        public Transfer save(Transfer t) {
            Db.queries++;
            Rows.setId(t, ++Db.transferSeq);
            Db.tx().newTransfers.add(t);
            return t;
        }

        @Override
        public Optional<Transfer> findById(Long id) {
            Db.queries++;
            return Db.transfers.stream().filter(t -> t.getId().equals(id)).findFirst();
        }

        @Override
        public List<Transfer> findAll() {
            Db.queries++;
            return new ArrayList<>(Db.transfers);
        }

        @Override
        public long count() { return Db.transfers.size(); }
    }

    static final class Entries implements LedgerEntryRepository {
        @Override
        public LedgerEntry save(LedgerEntry e) {
            Db.queries++;
            Rows.setId(e, ++Db.entrySeq);
            Db.tx().newEntries.add(e);
            return e;
        }

        @Override
        public Optional<LedgerEntry> findById(Long id) {
            Db.queries++;
            return Db.entries.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public List<LedgerEntry> findAll() {
            Db.queries++;
            return new ArrayList<>(Db.entries);
        }

        @Override
        public long count() { return Db.entries.size(); }

        @Override
        public Page<LedgerEntry> findByAccountIdAndCreatedAtBetweenOrderByCreatedAtDesc(
                Long accountId, Instant from, Instant to, Pageable pageable) {
            Db.queries++;
            List<LedgerEntry> hits = new ArrayList<>();
            for (int i = Db.entries.size() - 1; i >= 0; i--) {
                LedgerEntry e = Db.entries.get(i);
                if (e.getAccountId().equals(accountId) && between(e, from, to)) {
                    hits.add(e);
                }
            }
            int start = Math.min(pageable.getPageNumber() * pageable.getPageSize(), hits.size());
            int end = Math.min(start + pageable.getPageSize(), hits.size());
            return new Page<>(new ArrayList<>(hits.subList(start, end)),
                    pageable.getPageNumber(), pageable.getPageSize(), hits.size());
        }

        @Override
        public List<LedgerEntry> findByTransferId(Long transferId) {
            Db.queries++;
            List<LedgerEntry> hits = new ArrayList<>();
            for (LedgerEntry e : Db.entries) {
                if (e.getTransferId().equals(transferId)) {
                    hits.add(e);
                }
            }
            return hits;
        }

        @Override
        public List<LedgerEntry> findAllCreditEntries() {
            Db.queries++;
            List<LedgerEntry> hits = new ArrayList<>();
            for (LedgerEntry e : Db.entries) {
                if (e.getType() == EntryType.CREDIT) {
                    hits.add(e);
                }
            }
            return hits;
        }

        @Override
        public List<ReconciliationJoinRow> findMatchedIndexedJoin() {
            Db.queries++;
            List<ReconciliationJoinRow> rows = new ArrayList<>();
            for (LedgerEntry e : Db.entries) {
                if (e.getType() == EntryType.CREDIT) {
                    ExternalStatementRecord s = Db.statementByReference.get(e.getTransferId());
                    rows.add(new ReconciliationJoinRow(e.getTransferId(), e.getAmount(),
                            s == null ? null : s.getAmount()));
                }
            }
            return rows;
        }

        @Override
        public Optional<BigDecimal> sumByAccountAndTypeAndRange(Long accountId, EntryType type, Instant from, Instant to) {
            Db.queries++;
            BigDecimal sum = null;
            for (LedgerEntry e : Db.entries) {
                if (e.getAccountId().equals(accountId) && e.getType() == type && between(e, from, to)) {
                    sum = sum == null ? e.getAmount() : sum.add(e.getAmount());
                }
            }
            return Optional.ofNullable(sum);
        }

        private static boolean between(LedgerEntry e, Instant from, Instant to) {
            return e.getCreatedAt().compareTo(from) >= 0 && e.getCreatedAt().compareTo(to) <= 0;
        }
    }

    static final class Statements implements ExternalStatementRecordRepository {
        @Override
        public ExternalStatementRecord save(ExternalStatementRecord r) {
            Db.queries++;
            Db.statementByReference.put(r.getReferenceId(), r);
            return r;
        }

        @Override
        public Optional<ExternalStatementRecord> findById(Long id) { return Optional.empty(); }

        @Override
        public List<ExternalStatementRecord> findAll() { return new ArrayList<>(Db.statementByReference.values()); }

        @Override
        public long count() { return Db.statementByReference.size(); }

        @Override
        public Optional<ExternalStatementRecord> findByReferenceId(Long referenceId) {
            Db.queries++;
            return Optional.ofNullable(Db.statementByReference.get(referenceId));
        }
    }

    static final class Runs implements ReconciliationRunRepository {
        @Override
        public ReconciliationRun save(ReconciliationRun r) {
            Db.queries++;
            Rows.setId(r, ++Db.runSeq);
            Db.tx().newRuns.add(r);
            return r;
        }

        @Override
        public Optional<ReconciliationRun> findById(Long id) {
            Db.queries++;
            return Db.runs.stream().filter(r -> r.getId().equals(id)).findFirst();
        }

        @Override
        public List<ReconciliationRun> findAll() {
            Db.queries++;
            return new ArrayList<>(Db.runs);
        }

        @Override
        public long count() { return Db.runs.size(); }
    }
}
