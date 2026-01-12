package com.prep.ledger.controller;

import com.prep.ledger.dto.JournalEntryResponse;
import com.prep.ledger.dto.PostJournalEntryRequest;
import com.prep.ledger.service.TransactionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/journal-entries")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<JournalEntryResponse> postJournalEntry(@Valid @RequestBody PostJournalEntryRequest request) {
        JournalEntryResponse response = transactionService.postJournalEntry(request);
        
        if (response.getAlreadyExists()) {
            return ResponseEntity.ok(response);
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JournalEntryResponse> getJournalEntry(@PathVariable Long id) {
        JournalEntryResponse response = transactionService.getJournalEntry(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/reverse")
    public ResponseEntity<JournalEntryResponse> reverseJournalEntry(
            @PathVariable Long id,
            @RequestParam String reversalIdempotencyKey) {
        JournalEntryResponse response = transactionService.reverseJournalEntry(id, reversalIdempotencyKey);
        
        if (response.getAlreadyExists()) {
            return ResponseEntity.ok(response);
        }
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
