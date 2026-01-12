package com.prep.ledger.controller;

import com.prep.ledger.dto.*;
import com.prep.ledger.service.ReportingService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportingController {

    private final ReportingService reportingService;

    @GetMapping("/trial-balance")
    public ResponseEntity<TrialBalanceResponse> getTrialBalance() {
        TrialBalanceResponse response = reportingService.getTrialBalance();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/balance-sheet")
    public ResponseEntity<BalanceSheetResponse> getBalanceSheet() {
        BalanceSheetResponse response = reportingService.getBalanceSheet();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/accounts/{accountId}/transactions")
    public ResponseEntity<TransactionHistoryResponse> getAccountTransactionHistory(
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {

        if (size > 50) {
            size = 50;
        }

        TransactionHistoryResponse response = reportingService.getAccountTransactionHistory(accountId, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/loan-aging")
    public ResponseEntity<LoanAgingResponse> getLoanAgingReport() {
        LoanAgingResponse response = reportingService.getLoanAgingReport();
        return ResponseEntity.ok(response);
    }
}
