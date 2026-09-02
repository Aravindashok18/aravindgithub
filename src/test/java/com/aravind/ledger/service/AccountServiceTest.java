package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateAccountRequest;
import com.aravind.ledger.dto.UpdateAccountRequest;
import com.aravind.ledger.entity.Account;
import com.aravind.ledger.entity.AccountStatus;
import com.aravind.ledger.exception.AccountNotFoundException;
import com.aravind.ledger.exception.DuplicateAccountNumberException;
import com.aravind.ledger.repository.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    private CreateAccountRequest createRequest;

    @BeforeEach
    void setUp() {
        createRequest = new CreateAccountRequest();
        createRequest.setAccountNumber("ACC-1001");
        createRequest.setOwnerName("Aravind Ashok");
        createRequest.setOpeningBalance(new BigDecimal("500.00"));
    }

    @Test
    void createAccount_savesAndReturnsNewAccount() {
        when(accountRepository.existsByAccountNumber("ACC-1001")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = accountService.createAccount(createRequest);

        assertThat(result.getAccountNumber()).isEqualTo("ACC-1001");
        assertThat(result.getOwnerName()).isEqualTo("Aravind Ashok");
        assertThat(result.getBalance()).isEqualByComparingTo("500.00");
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void createAccount_duplicateAccountNumber_throws() {
        when(accountRepository.existsByAccountNumber("ACC-1001")).thenReturn(true);

        assertThatThrownBy(() -> accountService.createAccount(createRequest))
                .isInstanceOf(DuplicateAccountNumberException.class);

        verify(accountRepository, never()).save(any());
    }

    @Test
    void getAccount_found_returnsAccount() {
        Account account = new Account("ACC-1001", "Aravind Ashok", BigDecimal.TEN);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        Account result = accountService.getAccount(1L);

        assertThat(result).isSameAs(account);
    }

    @Test
    void getAccount_notFound_throws() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccount(99L))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void listAccounts_returnsAllFromRepository() {
        List<Account> accounts = List.of(
                new Account("ACC-1", "A", BigDecimal.ZERO),
                new Account("ACC-2", "B", BigDecimal.ZERO));
        when(accountRepository.findAll()).thenReturn(accounts);

        assertThat(accountService.listAccounts()).hasSize(2);
    }

    @Test
    void updateAccount_updatesOwnerNameAndStatus() {
        Account account = new Account("ACC-1001", "Old Name", BigDecimal.ZERO);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        UpdateAccountRequest request = new UpdateAccountRequest();
        request.setOwnerName("New Name");
        request.setStatus(AccountStatus.FROZEN);

        Account result = accountService.updateAccount(1L, request);

        assertThat(result.getOwnerName()).isEqualTo("New Name");
        assertThat(result.getStatus()).isEqualTo(AccountStatus.FROZEN);
    }

    @Test
    void updateAccount_nullStatus_leavesStatusUnchanged() {
        Account account = new Account("ACC-1001", "Old Name", BigDecimal.ZERO);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        UpdateAccountRequest request = new UpdateAccountRequest();
        request.setOwnerName("New Name");
        request.setStatus(null);

        Account result = accountService.updateAccount(1L, request);

        assertThat(result.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void closeAccount_setsStatusToClosed() {
        Account account = new Account("ACC-1001", "Owner", BigDecimal.ZERO);
        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        accountService.closeAccount(1L);

        assertThat(account.getStatus()).isEqualTo(AccountStatus.CLOSED);
    }
}
