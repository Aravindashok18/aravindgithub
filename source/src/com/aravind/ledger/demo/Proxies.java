package com.aravind.ledger.demo;

import com.aravind.ledger.dto.CreateAccountRequest;
import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.dto.UpdateAccountRequest;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.ReconciliationRun;
import com.aravind.ledger.entity.ReconciliationStrategy;
import com.aravind.ledger.entity.Transfer;
import com.aravind.ledger.repository.AccountRepository;
import com.aravind.ledger.repository.ExternalStatementRecordRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.ReconciliationRunRepository;
import com.aravind.ledger.repository.TransferRepository;
import com.aravind.ledger.service.AccountService;
import com.aravind.ledger.service.ReconciliationService;
import com.aravind.ledger.service.TransferAttemptExecutor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

/**
 * Spring wraps every @Transactional bean in a generated subclass that opens a
 * transaction, calls the real method and commits. A browser can't generate
 * classes at run time, so the demo writes those three wrappers by hand.
 */
final class Proxies {

    private Proxies() { }

    static final class Accounts extends AccountService {
        Accounts(AccountRepository repository) { super(repository); }

        @Override
        public Account createAccount(CreateAccountRequest request) {
            return Db.required(() -> super.createAccount(request));
        }

        @Override
        public Account updateAccount(Long id, UpdateAccountRequest request) {
            return Db.required(() -> super.updateAccount(id, request));
        }

        @Override
        public void closeAccount(Long id) {
            Db.required(() -> {
                super.closeAccount(id);
                return null;
            });
        }
    }

    static final class Attempts extends TransferAttemptExecutor {
        static int attempts;

        Attempts(AccountRepository a, TransferRepository t, LedgerEntryRepository l) { super(a, t, l); }

        @Override
        public Transfer attempt(CreateTransferRequest request) {
            attempts++;
            Race.log("read");
            try {
                Transfer saved = Db.requiresNew(() -> super.attempt(request));
                Race.log("commit");
                return saved;
            } catch (ObjectOptimisticLockingFailureException ex) {
                Race.log("conflict");
                throw ex;
            }
        }
    }

    static final class Reconciliation extends ReconciliationService {
        Reconciliation(LedgerEntryRepository l, ExternalStatementRecordRepository s, ReconciliationRunRepository r) {
            super(l, s, r);
        }

        @Override
        public ReconciliationRun runReconciliation(ReconciliationStrategy strategy) {
            return Db.required(() -> super.runReconciliation(strategy));
        }
    }
}
