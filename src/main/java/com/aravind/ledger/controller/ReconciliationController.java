package com.aravind.ledger.controller;

import com.aravind.ledger.dto.ReconciliationRunResponse;
import com.aravind.ledger.entity.ReconciliationStrategy;
import com.aravind.ledger.service.ReconciliationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reconciliation/runs")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping
    public ResponseEntity<ReconciliationRunResponse> runReconciliation(
            @RequestParam(defaultValue = "INDEXED_JOIN") ReconciliationStrategy strategy) {
        var run = reconciliationService.runReconciliation(strategy);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ReconciliationRunResponse(run));
    }

    @GetMapping
    public List<ReconciliationRunResponse> listRuns() {
        return reconciliationService.listRuns().stream().map(ReconciliationRunResponse::new).toList();
    }

    @GetMapping("/{id}")
    public ReconciliationRunResponse getRun(@PathVariable Long id) {
        return new ReconciliationRunResponse(reconciliationService.getRun(id));
    }
}
