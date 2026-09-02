package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.entity.Transfer;
import com.aravind.ledger.repository.TransferRepository;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TransferService {

    private static final int MAX_ATTEMPTS = 20;

    private final TransferAttemptExecutor attemptExecutor;
    private final TransferRepository transferRepository;

    public TransferService(TransferAttemptExecutor attemptExecutor, TransferRepository transferRepository) {
        this.attemptExecutor = attemptExecutor;
        this.transferRepository = transferRepository;
    }

    /**
     * Retries the whole transfer attempt when two concurrent transfers
     * touch the same account and lose the optimistic-locking race, so a
     * legitimate transfer isn't rejected just because it collided with
     * another one in flight.
     */
    public Transfer transfer(CreateTransferRequest request) {
        ObjectOptimisticLockingFailureException lastConflict = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return attemptExecutor.attempt(request);
            } catch (ObjectOptimisticLockingFailureException ex) {
                lastConflict = ex;
                try {
                    Thread.sleep(ThreadLocalRandom.current().nextInt(5, 20));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw lastConflict;
                }
            }
        }
        throw lastConflict;
    }

    public Transfer getTransfer(Long id) {
        return transferRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Transfer not found: " + id));
    }

    public List<Transfer> listTransfers() {
        return transferRepository.findAll();
    }
}
