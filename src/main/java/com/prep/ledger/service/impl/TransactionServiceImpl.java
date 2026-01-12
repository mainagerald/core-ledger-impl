package com.prep.ledger.service.impl;

import com.prep.ledger.domain.*;
import com.prep.ledger.domain.enums.Currency;
import com.prep.ledger.domain.enums.JournalEntryStatus;
import com.prep.ledger.dto.*;
import com.prep.ledger.exception.AccountingException;
import com.prep.ledger.exception.ResourceNotFoundException;
import com.prep.ledger.repository.AccountRepository;
import com.prep.ledger.repository.JournalEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements com.prep.ledger.service.TransactionService {

    private final JournalEntryRepository journalEntryRepository;
    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public JournalEntryResponse postJournalEntry(PostJournalEntryRequest request) {
        Optional<JournalEntry> existing = journalEntryRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            JournalEntryResponse response = mapToResponse(existing.get());
            response.setAlreadyExists(true);
            return response;
        }

        validateJournalEntry(request);

        Map<String, Account> accountCache = new HashMap<>();
        for (JournalEntryLineRequest lineRequest : request.getEntries()) {
            Account account = accountRepository.findByCode(lineRequest.getAccountCode())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Account not found with code: " + lineRequest.getAccountCode()));
            accountCache.put(lineRequest.getAccountCode(), account);
        }

        String currency = accountCache.values().iterator().next().getCurrency().getCode();

        JournalEntry journalEntry = JournalEntry.builder()
                .idempotencyKey(request.getIdempotencyKey())
                .description(request.getDescription())
                .currency(Currency.valueOf(currency))
                .status(JournalEntryStatus.POSTED)
                .postedAt(LocalDateTime.now())
                .build();

        for (JournalEntryLineRequest lineRequest : request.getEntries()) {
            Account account = accountCache.get(lineRequest.getAccountCode());

            LedgerLine line = LedgerLine.builder()
                    .account(account)
                    .debit(lineRequest.getDebit())
                    .credit(lineRequest.getCredit())
                    .currency(currency)
                    .build();

            journalEntry.addLine(line);
        }

        journalEntry = journalEntryRepository.save(journalEntry);

        JournalEntryResponse response = mapToResponse(journalEntry);
        response.setAlreadyExists(false);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public JournalEntryResponse getJournalEntry(Long id) {
        JournalEntry journalEntry = journalEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found with id: " + id));
        return mapToResponse(journalEntry);
    }

    @Override
    @Transactional
    public JournalEntryResponse reverseJournalEntry(Long id, String reversalIdempotencyKey) {
        JournalEntry original = journalEntryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found with id: " + id));

        if (original.getStatus() == JournalEntryStatus.REVERSED) {
            throw new AccountingException("Journal entry is already reversed");
        }

        Optional<JournalEntry> existingReversal = journalEntryRepository.findByIdempotencyKey(reversalIdempotencyKey);
        if (existingReversal.isPresent()) {
            JournalEntryResponse response = mapToResponse(existingReversal.get());
            response.setAlreadyExists(true);
            return response;
        }

        JournalEntry reversal = JournalEntry.builder()
                .idempotencyKey(reversalIdempotencyKey)
                .description("REVERSAL: " + original.getDescription())
                .currency(original.getCurrency())
                .status(JournalEntryStatus.POSTED)
                .postedAt(LocalDateTime.now())
                .reverses(original)
                .build();

        for (LedgerLine originalLine : original.getLines()) {
            LedgerLine reversalLine = LedgerLine.builder()
                    .account(originalLine.getAccount())
                    .debit(originalLine.getCredit())
                    .credit(originalLine.getDebit())
                    .currency(originalLine.getCurrency())
                    .build();

            reversal.addLine(reversalLine);
        }

        reversal = journalEntryRepository.save(reversal);

        original.setStatus(JournalEntryStatus.REVERSED);
        original.setReversedBy(reversal);
        journalEntryRepository.save(original);

        JournalEntryResponse response = mapToResponse(reversal);
        response.setAlreadyExists(false);
        return response;
    }

    private void validateJournalEntry(PostJournalEntryRequest request) {
        if (request.getEntries().size() < 2) {
            throw new AccountingException("Journal entry must have at least 2 lines");
        }

        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;
        Set<String> currencies = new HashSet<>();

        for (JournalEntryLineRequest line : request.getEntries()) {
            if (line.getDebit().compareTo(BigDecimal.ZERO) > 0 && 
                line.getCredit().compareTo(BigDecimal.ZERO) > 0) {
                throw new AccountingException(
                        "A ledger line cannot have both debit and credit amounts");
            }

            if (line.getDebit().compareTo(BigDecimal.ZERO) == 0 && 
                line.getCredit().compareTo(BigDecimal.ZERO) == 0) {
                throw new AccountingException(
                        "A ledger line must have either a debit or credit amount");
            }

            totalDebits = totalDebits.add(line.getDebit());
            totalCredits = totalCredits.add(line.getCredit());

            Account account = accountRepository.findByCode(line.getAccountCode())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Account not found with code: " + line.getAccountCode()));
            currencies.add(account.getCurrency().getCode());
        }

        if (totalDebits.compareTo(totalCredits) != 0) {
            throw new AccountingException(
                    String.format("Debits (%.2f) must equal credits (%.2f)", 
                            totalDebits, totalCredits));
        }

        if (currencies.size() > 1) {
            throw new AccountingException(
                    "All accounts in a journal entry must have the same currency. Found: " + currencies);
        }
    }

    private JournalEntryResponse mapToResponse(JournalEntry journalEntry) {
        List<LedgerLineResponse> lines = journalEntry.getLines().stream()
                .map(line -> LedgerLineResponse.builder()
                        .id(line.getId())
                        .accountCode(line.getAccount().getCode())
                        .accountName(line.getAccount().getName())
                        .debit(line.getDebit())
                        .credit(line.getCredit())
                        .currency(line.getCurrency())
                        .createdAt(line.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return JournalEntryResponse.builder()
                .id(journalEntry.getId())
                .idempotencyKey(journalEntry.getIdempotencyKey())
                .description(journalEntry.getDescription())
                .currency(journalEntry.getCurrency())
                .status(journalEntry.getStatus())
                .postedAt(journalEntry.getPostedAt())
                .createdAt(journalEntry.getCreatedAt())
                .lines(lines)
                .alreadyExists(false)
                .build();
    }
}
