package com.prep.ledger.service;

import com.prep.ledger.dto.JournalEntryResponse;
import com.prep.ledger.dto.PostJournalEntryRequest;

public interface TransactionService {

    JournalEntryResponse postJournalEntry(PostJournalEntryRequest request);

    JournalEntryResponse getJournalEntry(Long id);

    JournalEntryResponse reverseJournalEntry(Long id, String reversalIdempotencyKey);
}
