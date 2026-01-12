package com.prep.ledger.service.impl;

import com.prep.ledger.config.LedgerProperties;
import com.prep.ledger.domain.JournalEntry;
import com.prep.ledger.domain.Loan;
import com.prep.ledger.domain.enums.LoanStatus;
import com.prep.ledger.dto.*;
import com.prep.ledger.exception.AccountingException;
import com.prep.ledger.exception.DuplicateResourceException;
import com.prep.ledger.exception.ResourceNotFoundException;
import com.prep.ledger.repository.JournalEntryRepository;
import com.prep.ledger.repository.LoanRepository;
import com.prep.ledger.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoanServiceImpl implements com.prep.ledger.service.LoanService {

    private final LoanRepository loanRepository;
    private final TransactionService transactionService;
    private final JournalEntryRepository journalEntryRepository;
    private final LedgerProperties ledgerProperties;

    @Override
    @Transactional
    public LoanResponse createLoan(CreateLoanRequest request) {
        if (loanRepository.existsByLoanNumber(request.getLoanNumber())) {
            throw new DuplicateResourceException("Loan with number " + request.getLoanNumber() + " already exists");
        }

        Loan loan = Loan.builder()
                .loanNumber(request.getLoanNumber())
                .borrowerId(request.getBorrowerId())
                .principalAmount(request.getPrincipalAmount())
                .currency(request.getCurrency())
                .interestRate(request.getInterestRate())
                .status(LoanStatus.PENDING)
                .dueDate(request.getDueDate())
                .build();

        loan = loanRepository.save(loan);

        return mapToResponse(loan);
    }

    @Override
    @Transactional
    public LoanResponse disburseLoan(Long loanId, DisburseLoanRequest request) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with id: " + loanId));

        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new AccountingException("Only pending loans can be disbursed. Current status: " + loan.getStatus());
        }

        List<JournalEntryLineRequest> entries = new ArrayList<>();

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(request.getLoansReceivableAccountCode())
                .debit(loan.getPrincipalAmount())
                .credit(BigDecimal.ZERO)
                .build());

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(request.getCashAccountCode())
                .debit(BigDecimal.ZERO)
                .credit(loan.getPrincipalAmount())
                .build());

        PostJournalEntryRequest jeRequest = PostJournalEntryRequest.builder()
                .idempotencyKey(request.getIdempotencyKey())
                .description("Loan disbursement for loan " + loan.getLoanNumber())
                .entries(entries)
                .build();

        JournalEntryResponse jeResponse = transactionService.postJournalEntry(jeRequest);

        if (!jeResponse.getAlreadyExists()) {
            JournalEntry journalEntry = journalEntryRepository.findById(jeResponse.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found with id: " + jeResponse.getId()));
            
            loan.setStatus(LoanStatus.ACTIVE);
            loan.setDisbursementDate(LocalDate.now());
            loan.setDisbursementJournalEntry(journalEntry);
            loan = loanRepository.save(loan);
        }

        if (request.getOriginationFee() != null && 
            request.getOriginationFee().compareTo(BigDecimal.ZERO) > 0 &&
            request.getFeeIncomeAccountCode() != null) {

            List<JournalEntryLineRequest> feeEntries = new ArrayList<>();

            feeEntries.add(JournalEntryLineRequest.builder()
                    .accountCode(ledgerProperties.getAccountCodes().getLoanOriginationFeeReceivable())
                    .debit(request.getOriginationFee())
                    .credit(BigDecimal.ZERO)
                    .build());

            feeEntries.add(JournalEntryLineRequest.builder()
                    .accountCode(request.getFeeIncomeAccountCode())
                    .debit(BigDecimal.ZERO)
                    .credit(request.getOriginationFee())
                    .build());

            PostJournalEntryRequest feeJeRequest = PostJournalEntryRequest.builder()
                    .idempotencyKey(request.getIdempotencyKey() + "-fee")
                    .description("Origination fee for loan " + loan.getLoanNumber())
                    .entries(feeEntries)
                    .build();

            transactionService.postJournalEntry(feeJeRequest);
        }

        return mapToResponse(loan);
    }

    @Override
    @Transactional
    public LoanResponse repayLoan(Long loanId, RepayLoanRequest request) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with id: " + loanId));

        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new AccountingException("Only active loans can be repaid. Current status: " + loan.getStatus());
        }

        BigDecimal totalRepayment = request.getPrincipalAmount().add(request.getInterestAmount());

        List<JournalEntryLineRequest> entries = new ArrayList<>();

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(request.getCashAccountCode())
                .debit(totalRepayment)
                .credit(BigDecimal.ZERO)
                .build());

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(request.getLoansReceivableAccountCode())
                .debit(BigDecimal.ZERO)
                .credit(request.getPrincipalAmount())
                .build());

        if (request.getInterestAmount().compareTo(BigDecimal.ZERO) > 0) {
            entries.add(JournalEntryLineRequest.builder()
                    .accountCode(request.getInterestIncomeAccountCode())
                    .debit(BigDecimal.ZERO)
                    .credit(request.getInterestAmount())
                    .build());
        }

        PostJournalEntryRequest jeRequest = PostJournalEntryRequest.builder()
                .idempotencyKey(request.getIdempotencyKey())
                .description("Repayment for loan " + loan.getLoanNumber())
                .entries(entries)
                .build();

        transactionService.postJournalEntry(jeRequest);

        if (request.getPrincipalAmount().compareTo(loan.getPrincipalAmount()) >= 0) {
            loan.setStatus(LoanStatus.CLOSED);
            loan = loanRepository.save(loan);
        }

        return mapToResponse(loan);
    }

    @Override
    @Transactional
    public LoanResponse writeOffLoan(Long loanId, String idempotencyKey) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with id: " + loanId));

        if (loan.getStatus() != LoanStatus.ACTIVE && loan.getStatus() != LoanStatus.DEFAULTED) {
            throw new AccountingException("Only active or defaulted loans can be written off");
        }

        List<JournalEntryLineRequest> entries = new ArrayList<>();

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(ledgerProperties.getAccountCodes().getBadDebtExpense())
                .debit(loan.getPrincipalAmount())
                .credit(BigDecimal.ZERO)
                .build());

        entries.add(JournalEntryLineRequest.builder()
                .accountCode(ledgerProperties.getAccountCodes().getLoansReceivable())
                .debit(BigDecimal.ZERO)
                .credit(loan.getPrincipalAmount())
                .build());

        PostJournalEntryRequest jeRequest = PostJournalEntryRequest.builder()
                .idempotencyKey(idempotencyKey)
                .description("Write-off for loan " + loan.getLoanNumber())
                .entries(entries)
                .build();

        transactionService.postJournalEntry(jeRequest);

        loan.setStatus(LoanStatus.WRITTEN_OFF);
        loan = loanRepository.save(loan);

        return mapToResponse(loan);
    }

    @Override
    @Transactional(readOnly = true)
    public LoanResponse getLoan(Long id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with id: " + id));
        return mapToResponse(loan);
    }

    @Override
    @Transactional(readOnly = true)
    public LoanResponse getLoanByNumber(String loanNumber) {
        Loan loan = loanRepository.findByLoanNumber(loanNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found with number: " + loanNumber));
        return mapToResponse(loan);
    }

    private LoanResponse mapToResponse(Loan loan) {
        return LoanResponse.builder()
                .id(loan.getId())
                .loanNumber(loan.getLoanNumber())
                .borrowerId(loan.getBorrowerId())
                .principalAmount(loan.getPrincipalAmount())
                .currency(loan.getCurrency())
                .interestRate(loan.getInterestRate())
                .status(loan.getStatus())
                .disbursementDate(loan.getDisbursementDate())
                .dueDate(loan.getDueDate())
                .disbursementJournalEntryId(
                        loan.getDisbursementJournalEntry() != null 
                        ? loan.getDisbursementJournalEntry().getId() 
                        : null)
                .createdAt(loan.getCreatedAt())
                .updatedAt(loan.getUpdatedAt())
                .build();
    }
}
