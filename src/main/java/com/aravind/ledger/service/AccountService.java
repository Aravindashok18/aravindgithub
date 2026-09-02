package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateAccountRequest;
import com.aravind.ledger.dto.UpdateAccountRequest;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.AccountStatus;
import com.aravind.ledger.exception.AccountNotFoundException;
import com.aravind.ledger.exception.DuplicateAccountNumberException;
import com.aravind.ledger.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AccountService {

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account createAccount(CreateAccountRequest request) {
        if (accountRepository.existsByAccountNumber(request.getAccountNumber())) {
            throw new DuplicateAccountNumberException(request.getAccountNumber());
        }
        Account account = new Account(request.getAccountNumber(), request.getOwnerName(), request.getOpeningBalance());
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(Long id) {
        return accountRepository.findById(id).orElseThrow(() -> new AccountNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Account> listAccounts() {
        return accountRepository.findAll();
    }

    @Transactional
    public Account updateAccount(Long id, UpdateAccountRequest request) {
        Account account = getAccount(id);
        account.setOwnerName(request.getOwnerName());
        if (request.getStatus() != null) {
            account.setStatus(request.getStatus());
        }
        return account;
    }

    @Transactional
    public void closeAccount(Long id) {
        Account account = getAccount(id);
        account.setStatus(AccountStatus.CLOSED);
    }
}
