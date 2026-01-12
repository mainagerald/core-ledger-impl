package com.prep.ledger.controller;

import com.prep.ledger.dto.*;
import com.prep.ledger.service.LoanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    @PostMapping
    public ResponseEntity<LoanResponse> createLoan(@Valid @RequestBody CreateLoanRequest request) {
        LoanResponse response = loanService.createLoan(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanResponse> getLoan(@PathVariable Long id) {
        LoanResponse response = loanService.getLoan(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/number/{loanNumber}")
    public ResponseEntity<LoanResponse> getLoanByNumber(@PathVariable String loanNumber) {
        LoanResponse response = loanService.getLoanByNumber(loanNumber);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/disburse")
    public ResponseEntity<LoanResponse> disburseLoan(
            @PathVariable Long id,
            @Valid @RequestBody DisburseLoanRequest request) {
        LoanResponse response = loanService.disburseLoan(id, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/repay")
    public ResponseEntity<LoanResponse> repayLoan(
            @PathVariable Long id,
            @Valid @RequestBody RepayLoanRequest request) {
        LoanResponse response = loanService.repayLoan(id, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/writeoff")
    public ResponseEntity<LoanResponse> writeOffLoan(
            @PathVariable Long id,
            @RequestParam String idempotencyKey) {
        LoanResponse response = loanService.writeOffLoan(id, idempotencyKey);
        return ResponseEntity.ok(response);
    }
}
