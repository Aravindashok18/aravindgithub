package com.aravind.ledger.demo;

import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.ExternalStatementRecord;
import com.aravind.ledger.entity.LedgerEntry;
import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.Transfer;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * In-memory stand-in for MySQL + JPA, used only by the browser demo.
 * It keeps the three behaviours the ledger's service code depends on:
 * a transaction that commits everything or nothing, managed entities whose
 * changes are written on commit, and an optimistic @Version check.
 */
final class Db {

    /** Committed rows. */
    static final Map<Long, Account> accounts = new LinkedHashMap<>();
    static final List<Transfer> transfers = new ArrayList<>();
    static final List<LedgerEntry> entries = new ArrayList<>();
    static final List<ReconciliationRun> runs = new ArrayList<>();
    static final Map<Long, ExternalStatementRecord> statementByReference = new HashMap<>();

    static long accountSeq;
    static long transferSeq;
    static long entrySeq;
    static long runSeq;

    /** Counters the page shows. */
    static int queries;
    static int commits;
    static int rollbacks;

    /** Runs just before a commit, so the race demo can let another request in. */
    static Runnable beforeCommit;

    private static Tx current;

    private Db() { }

    static final class Tx {
        final Tx suspended;
        final Map<Long, Account> managed = new LinkedHashMap<>();
        final Map<Long, Long> loadedVersion = new HashMap<>();
        final Map<Long, String> loadedState = new HashMap<>();
        final List<Account> newAccounts = new ArrayList<>();
        final List<Transfer> newTransfers = new ArrayList<>();
        final List<LedgerEntry> newEntries = new ArrayList<>();
        final List<ReconciliationRun> newRuns = new ArrayList<>();

        Tx(Tx suspended) { this.suspended = suspended; }
    }

    /** @Transactional(REQUIRED): join the open transaction, or start one. */
    static <T> T required(Supplier<T> work) {
        return current != null ? work.get() : requiresNew(work);
    }

    /** @Transactional(REQUIRES_NEW): always a transaction of its own. */
    static <T> T requiresNew(Supplier<T> work) {
        Tx tx = new Tx(current);
        current = tx;
        T result;
        try {
            result = work.get();
        } catch (RuntimeException ex) {
            rollbacks++;
            current = tx.suspended;
            throw ex;
        }
        current = tx.suspended;
        if (beforeCommit != null) {
            beforeCommit.run();
        }
        commit(tx);
        return result;
    }

    static Tx tx() { return current; }

    /** What EntityManager.find does: one managed copy per row per transaction. */
    static Account loadAccount(Long id) {
        queries++;
        Account committed = accounts.get(id);
        if (current == null) {
            return committed == null ? null : Rows.copy(committed);
        }
        Account managed = current.managed.get(id);
        if (managed == null && committed != null) {
            managed = Rows.copy(committed);
            current.managed.put(id, managed);
            current.loadedVersion.put(id, committed.getVersion());
            current.loadedState.put(id, state(managed));
        }
        return managed;
    }

    private static String state(Account a) {
        return a.getOwnerName() + "|" + a.getBalance() + "|" + a.getStatus();
    }

    private static void commit(Tx tx) {
        // Dirty accounts first: UPDATE ... WHERE id = ? AND version = ?
        for (Map.Entry<Long, Account> e : tx.managed.entrySet()) {
            Account changed = e.getValue();
            if (state(changed).equals(tx.loadedState.get(e.getKey()))) {
                continue;
            }
            if (!accounts.get(e.getKey()).getVersion().equals(tx.loadedVersion.get(e.getKey()))) {
                rollbacks++;
                throw new ObjectOptimisticLockingFailureException(
                        "Row was updated by another transaction: Account#" + e.getKey());
            }
        }
        for (Map.Entry<Long, Account> e : tx.managed.entrySet()) {
            Account changed = e.getValue();
            if (!state(changed).equals(tx.loadedState.get(e.getKey()))) {
                Account row = Rows.copy(changed);
                Rows.setVersion(row, tx.loadedVersion.get(e.getKey()) + 1);
                accounts.put(e.getKey(), row);
                queries++;
            }
        }
        for (Account a : tx.newAccounts) {
            accounts.put(a.getId(), Rows.copy(a));
        }
        transfers.addAll(tx.newTransfers);
        entries.addAll(tx.newEntries);
        runs.addAll(tx.newRuns);
        commits++;
    }
}
