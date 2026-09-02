package com.aravind.ledger.controller;

import com.aravind.ledger.dto.CreateTransferRequest;
import com.aravind.ledger.dto.TransferResponse;
import com.aravind.ledger.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> createTransfer(@Valid @RequestBody CreateTransferRequest request) {
        var transfer = transferService.transfer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new TransferResponse(transfer));
    }

    @GetMapping
    public List<TransferResponse> listTransfers() {
        return transferService.listTransfers().stream().map(TransferResponse::new).toList();
    }

    @GetMapping("/{id}")
    public TransferResponse getTransfer(@PathVariable Long id) {
        return new TransferResponse(transferService.getTransfer(id));
    }
}
