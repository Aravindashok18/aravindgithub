package com.aravind.ledger.service;

import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.entity.Transfer;
import com.aravind.ledger.entity.TransferStatus;
import com.aravind.ledger.repository.TransferRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferAttemptExecutor attemptExecutor;

    @Mock
    private TransferRepository transferRepository;

    @InjectMocks
    private TransferService transferService;

    private CreateTransferRequest request() {
        CreateTransferRequest request = new CreateTransferRequest();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("25.00"));
        return request;
    }

    @Test
    void transfer_firstAttemptSucceeds_returnsResult() {
        Transfer transfer = new Transfer(1L, 2L, new BigDecimal("25.00"), null, TransferStatus.COMPLETED);
        when(attemptExecutor.attempt(any())).thenReturn(transfer);

        Transfer result = transferService.transfer(request());

        assertThat(result).isSameAs(transfer);
        verify(attemptExecutor, times(1)).attempt(any());
    }

    @Test
    void transfer_conflictsTwiceThenSucceeds_retriesAndReturnsResult() {
        Transfer transfer = new Transfer(1L, 2L, new BigDecimal("25.00"), null, TransferStatus.COMPLETED);
        when(attemptExecutor.attempt(any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(Object.class, 1L))
                .thenThrow(new ObjectOptimisticLockingFailureException(Object.class, 1L))
                .thenReturn(transfer);

        Transfer result = transferService.transfer(request());

        assertThat(result).isSameAs(transfer);
        verify(attemptExecutor, times(3)).attempt(any());
    }

    @Test
    void transfer_conflictsOnEveryAttempt_throwsAfterMaxAttempts() {
        when(attemptExecutor.attempt(any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(Object.class, 1L));

        assertThatThrownBy(() -> transferService.transfer(request()))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);

        verify(attemptExecutor, times(20)).attempt(any());
    }

    @Test
    void getTransfer_found_returnsTransfer() {
        Transfer transfer = new Transfer(1L, 2L, BigDecimal.TEN, null, TransferStatus.COMPLETED);
        when(transferRepository.findById(5L)).thenReturn(Optional.of(transfer));

        assertThat(transferService.getTransfer(5L)).isSameAs(transfer);
    }

    @Test
    void getTransfer_notFound_throws() {
        when(transferRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.getTransfer(99L))
                .isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void listTransfers_returnsAllFromRepository() {
        when(transferRepository.findAll()).thenReturn(List.of(
                new Transfer(1L, 2L, BigDecimal.ONE, null, TransferStatus.COMPLETED)));

        assertThat(transferService.listTransfers()).hasSize(1);
    }
}
