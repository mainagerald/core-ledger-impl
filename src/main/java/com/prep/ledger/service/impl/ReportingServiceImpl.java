package com.prep.ledger.service.impl;

import com.prep.ledger.domain.enums.AccountType;
import com.prep.ledger.domain.LedgerLine;
import com.prep.ledger.domain.Loan;
import com.prep.ledger.dto.*;
import com.prep.ledger.exception.ResourceNotFoundException;
import com.prep.ledger.repository.AccountRepository;
import com.prep.ledger.repository.LedgerLineRepository;
import com.prep.ledger.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportingServiceImpl implements com.prep.ledger.service.ReportingService {

    private final LedgerLineRepository ledgerLineRepository;
    private final AccountRepository accountRepository;
    private final LoanRepository loanRepository;

    @Override
    @Transactional(readOnly = true)
    public TrialBalanceResponse getTrialBalance() {
        List<Object[]> results = ledgerLineRepository.calculateTrialBalance();

        List<TrialBalanceResponse.TrialBalanceEntry> entries = new ArrayList<>();
        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        for (Object[] row : results) {
            AccountType accountType = (AccountType) row[0];
            BigDecimal debit = (BigDecimal) row[1];
            BigDecimal credit = (BigDecimal) row[2];
            BigDecimal balance = debit.subtract(credit);

            entries.add(TrialBalanceResponse.TrialBalanceEntry.builder()
                    .accountType(accountType)
                    .totalDebit(debit)
                    .totalCredit(credit)
                    .balance(balance)
                    .build());

            totalDebits = totalDebits.add(debit);
            totalCredits = totalCredits.add(credit);
        }

        return TrialBalanceResponse.builder()
                .entries(entries)
                .totalDebits(totalDebits)
                .totalCredits(totalCredits)
                .balanced(totalDebits.compareTo(totalCredits) == 0)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceSheetResponse getBalanceSheet() {
        List<Object[]> results = ledgerLineRepository.calculateTrialBalance();

        BigDecimal totalAssets = BigDecimal.ZERO;
        BigDecimal totalLiabilities = BigDecimal.ZERO;
        BigDecimal totalEquity = BigDecimal.ZERO;

        for (Object[] row : results) {
            AccountType accountType = (AccountType) row[0];
            BigDecimal debit = (BigDecimal) row[1];
            BigDecimal credit = (BigDecimal) row[2];
            BigDecimal balance = debit.subtract(credit);

            switch (accountType) {
                case ASSET:
                    totalAssets = totalAssets.add(balance);
                    break;
                case LIABILITY:
                    totalLiabilities = totalLiabilities.add(balance.negate());
                    break;
                case EQUITY:
                    totalEquity = totalEquity.add(balance.negate());
                    break;
                default:
                    break;
            }
        }

        BigDecimal leftSide = totalAssets;
        BigDecimal rightSide = totalLiabilities.add(totalEquity);

        return BalanceSheetResponse.builder()
                .totalAssets(totalAssets)
                .totalLiabilities(totalLiabilities)
                .totalEquity(totalEquity)
                .balanced(leftSide.compareTo(rightSide) == 0)
                .asOf(LocalDateTime.now())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionHistoryResponse getAccountTransactionHistory(
            Long accountId, Integer page, Integer size) {

        accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + accountId));

        Pageable pageable = PageRequest.of(page, size);
        Page<LedgerLine> ledgerLines = ledgerLineRepository.findByAccountIdOrderByCreatedAtDesc(accountId, pageable);

        BigDecimal runningBalance = ledgerLineRepository.calculateAccountBalance(accountId);

        List<TransactionHistoryResponse.TransactionHistoryEntry> entries = new ArrayList<>();

        for (LedgerLine line : ledgerLines.getContent()) {
            TransactionHistoryResponse.TransactionHistoryEntry entry = 
                    TransactionHistoryResponse.TransactionHistoryEntry.builder()
                    .journalEntryId(line.getJournalEntry().getId())
                    .description(line.getJournalEntry().getDescription())
                    .debit(line.getDebit())
                    .credit(line.getCredit())
                    .runningBalance(runningBalance)
                    .transactionDate(line.getCreatedAt())
                    .build();

            entries.add(entry);

            runningBalance = runningBalance.subtract(line.getDebit()).add(line.getCredit());
        }

        return TransactionHistoryResponse.builder()
                .transactions(entries)
                .page(page)
                .size(size)
                .totalElements(ledgerLines.getTotalElements())
                .totalPages(ledgerLines.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public LoanAgingResponse getLoanAgingReport() {
        LocalDate today = LocalDate.now();
        List<Loan> overdueLoans = loanRepository.findOverdueLoans(today);

        List<LoanAgingResponse.AgingBucket> buckets = new ArrayList<>();

        buckets.add(createAgingBucket("Current (0-29 days)", 0, 29, overdueLoans, today));
        buckets.add(createAgingBucket("30-59 days overdue", 30, 59, overdueLoans, today));
        buckets.add(createAgingBucket("60-89 days overdue", 60, 89, overdueLoans, today));
        buckets.add(createAgingBucket("90+ days overdue", 90, Integer.MAX_VALUE, overdueLoans, today));

        long totalLoans = buckets.stream().mapToLong(LoanAgingResponse.AgingBucket::getLoanCount).sum();
        BigDecimal totalOutstanding = buckets.stream()
                .map(LoanAgingResponse.AgingBucket::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return LoanAgingResponse.builder()
                .buckets(buckets)
                .totalLoans(totalLoans)
                .totalOutstanding(totalOutstanding)
                .build();
    }

    private LoanAgingResponse.AgingBucket createAgingBucket(
            String category, int minDays, int maxDays, List<Loan> loans, LocalDate today) {

        long count = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Loan loan : loans) {
            if (loan.getDueDate() == null) continue;

            long daysOverdue = ChronoUnit.DAYS.between(loan.getDueDate(), today);

            if (daysOverdue >= minDays && daysOverdue <= maxDays) {
                count++;
                totalAmount = totalAmount.add(loan.getPrincipalAmount());
            }
        }

        return LoanAgingResponse.AgingBucket.builder()
                .category(category)
                .minDays(minDays)
                .maxDays(maxDays == Integer.MAX_VALUE ? null : maxDays)
                .loanCount(count)
                .totalAmount(totalAmount)
                .build();
    }
}
