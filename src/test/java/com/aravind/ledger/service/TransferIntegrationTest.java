package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.AccountStatus;
import com.aravind.ledger.entity.EntryType;
import com.aravind.ledger.exception.AccountNotActiveException;
import com.aravind.ledger.exception.InsufficientBalanceException;
import com.aravind.ledger.repository.AccountRepository;
import com.aravind.ledger.repository.LedgerEntryRepository;
import com.aravind.ledger.repository.TransferRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercises real Spring-managed transactions against an H2 database (as
 * opposed to the Mockito-based {@link TransferServiceTest}) because
 * atomicity and optimistic-locking-under-concurrency can't be proven
 * against a mock -- they only mean something with a real transaction
 * manager and a real datastore behind it.
 */
@SpringBootTest
class TransferIntegrationTest {

    @Autowired
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @AfterEach
    void cleanUp() {
        ledgerEntryRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    private Account account(String number, BigDecimal balance, AccountStatus status) {
        Account account = new Account(number, "Owner " + number, balance);
        account.setStatus(status);
        return accountRepository.save(account);
    }

    @Test
    void transfer_movesFundsAndWritesMatchingLedgerEntries() {
        Account from = account("FROM-1", new BigDecimal("100.00"), AccountStatus.ACTIVE);
        Account to = account("TO-1", new BigDecimal("10.00"), AccountStatus.ACTIVE);

        CreateTransferRequest request = new CreateTransferRequest();
        request.setFromAccountId(from.getId());
        request.setToAccountId(to.getId());
        request.setAmount(new BigDecimal("30.00"));

        transferService.transfer(request);

        Account reloadedFrom = accountRepository.findById(from.getId()).orElseThrow();
        Account reloadedTo = accountRepository.findById(to.getId()).orElseThrow();
        assertThat(reloadedFrom.getBalance()).isEqualByComparingTo("70.00");
        assertThat(reloadedTo.getBalance()).isEqualByComparingTo("40.00");

        List<com.aravind.ledger.entity.LedgerEntry> fromEntries = ledgerEntryRepository.findAll().stream()
                .filter(e -> e.getAccountId().equals(from.getId()))
                .toList();
        assertThat(fromEntries).hasSize(1);
        assertThat(fromEntries.get(0).getType()).isEqualTo(EntryType.DEBIT);
    }

    @Test
    void transfer_amountExceedsBalance_throwsAndLeavesBalancesUntouched() {
        Account from = account("FROM-2", new BigDecimal("20.00"), AccountStatus.ACTIVE);
        Account to = account("TO-2", BigDecimal.ZERO, AccountStatus.ACTIVE);

        CreateTransferRequest request = new CreateTransferRequest();
        request.setFromAccountId(from.getId());
        request.setToAccountId(to.getId());
        request.setAmount(new BigDecimal("50.00"));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(accountRepository.findById(from.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("20.00");
        assertThat(accountRepository.findById(to.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("0.00");
        assertThat(transferRepository.findAll()).isEmpty();
    }

    @Test
    void transfer_toAccountNotActive_rollsBackTheAlreadyAppliedDebit() {
        Account from = account("FROM-3", new BigDecimal("100.00"), AccountStatus.ACTIVE);
        Account to = account("TO-3", BigDecimal.ZERO, AccountStatus.FROZEN);

        CreateTransferRequest request = new CreateTransferRequest();
        request.setFromAccountId(from.getId());
        request.setToAccountId(to.getId());
        request.setAmount(new BigDecimal("40.00"));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(AccountNotActiveException.class);

        // The debit was applied to the in-memory entity before the credit-leg
        // check failed, but the whole @Transactional attempt rolled back, so
        // the source account's balance in the database must be untouched.
        assertThat(accountRepository.findById(from.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("100.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
        assertThat(transferRepository.findAll()).isEmpty();
    }

    @Test
    void transfer_fromAccountNotActive_throwsBeforeTouchingEitherBalance() {
        Account from = account("FROM-4", new BigDecimal("100.00"), AccountStatus.FROZEN);
        Account to = account("TO-4", new BigDecimal("10.00"), AccountStatus.ACTIVE);

        CreateTransferRequest request = new CreateTransferRequest();
        request.setFromAccountId(from.getId());
        request.setToAccountId(to.getId());
        request.setAmount(new BigDecimal("10.00"));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(AccountNotActiveException.class);

        assertThat(accountRepository.findById(to.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("10.00");
    }

    @Test
    void concurrentTransfersFromSameAccount_neverOverdraftDespiteRacing() throws InterruptedException {
        Account from = account("FROM-5", new BigDecimal("100.00"), AccountStatus.ACTIVE);
        Account to = account("TO-5", BigDecimal.ZERO, AccountStatus.ACTIVE);

        int threadCount = 10;
        BigDecimal amountEach = new BigDecimal("10.00");
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                CreateTransferRequest request = new CreateTransferRequest();
                request.setFromAccountId(from.getId());
                request.setToAccountId(to.getId());
                request.setAmount(amountEach);
                ready.countDown();
                try {
                    go.await();
                    transferService.transfer(request);
                    succeeded.incrementAndGet();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        ready.await(5, TimeUnit.SECONDS);
        go.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        Account reloadedFrom = accountRepository.findById(from.getId()).orElseThrow();
        Account reloadedTo = accountRepository.findById(to.getId()).orElseThrow();

        // All 10 concurrent transfers should have succeeded (retried past
        // any optimistic-lock conflicts), and every dollar is accounted for
        // between the two accounts -- no lost or duplicated updates.
        assertThat(succeeded.get()).isEqualTo(threadCount);
        assertThat(reloadedFrom.getBalance()).isEqualByComparingTo("0.00");
        assertThat(reloadedTo.getBalance()).isEqualByComparingTo("100.00");
    }
}
