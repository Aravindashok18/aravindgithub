package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.entity.*;
import com.aravind.ledger.exception.AccountNotActiveException;
import com.aravind.ledger.exception.AccountNotFoundException;
import com.aravind.ledger.exception.InsufficientBalanceException;
import com.aravind.ledger.repository.AccountRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.TransferRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs a single transfer attempt inside its own transaction so that
 * {@link TransferService} can retry the whole attempt when an optimistic
 * lock conflict is detected under concurrent access, and so that any
 * failure on the credit leg rolls back the debit leg as well.
 */
@Component
public class TransferAttemptExecutor {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public TransferAttemptExecutor(AccountRepository accountRepository,
                                    TransferRepository transferRepository,
                                    LedgerEntryRepository ledgerEntryRepository) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Transfer attempt(CreateTransferRequest request) {
        Account from = accountRepository.findById(request.getFromAccountId())
                .orElseThrow(() -> new AccountNotFoundException(request.getFromAccountId()));
        Account to = accountRepository.findById(request.getToAccountId())
                .orElseThrow(() -> new AccountNotFoundException(request.getToAccountId()));

        if (from.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(from.getId());
        }
        if (from.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientBalanceException(from.getId());
        }

        // Debit leg first. Nothing is flushed to the database yet -- if the
        // credit leg's precondition below fails, the exception propagates
        // out of this @Transactional method and Spring rolls the whole
        // attempt back, so this debit is never committed.
        from.setBalance(from.getBalance().subtract(request.getAmount()));

        if (to.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(to.getId());
        }
        to.setBalance(to.getBalance().add(request.getAmount()));

        Transfer transfer = new Transfer(from.getId(), to.getId(), request.getAmount(),
                request.getMemo(), TransferStatus.COMPLETED);
        transfer = transferRepository.save(transfer);

        ledgerEntryRepository.save(new LedgerEntry(from.getId(), transfer.getId(),
                EntryType.DEBIT, request.getAmount(), from.getBalance()));
        ledgerEntryRepository.save(new LedgerEntry(to.getId(), transfer.getId(),
                EntryType.CREDIT, request.getAmount(), to.getBalance()));

        return transfer;
    }
}
