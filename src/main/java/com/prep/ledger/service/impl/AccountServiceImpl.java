package com.prep.ledger.service.impl;

import com.prep.ledger.domain.Account;
import com.prep.ledger.domain.AccountBalanceSnapshot;
import com.prep.ledger.dto.AccountBalanceResponse;
import com.prep.ledger.dto.AccountResponse;
import com.prep.ledger.dto.CreateAccountRequest;
import com.prep.ledger.exception.AccountingException;
import com.prep.ledger.exception.DuplicateResourceException;
import com.prep.ledger.exception.ResourceNotFoundException;
import com.prep.ledger.repository.AccountBalanceSnapshotRepository;
import com.prep.ledger.repository.AccountRepository;
import com.prep.ledger.repository.LedgerLineRepository;
import com.prep.ledger.service.AccountService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private static final int MAX_ACCOUNT_DEPTH = 4;
    private final AccountRepository accountRepository;
    private final LedgerLineRepository ledgerLineRepository;
    private final AccountBalanceSnapshotRepository snapshotRepository;

    @Override
    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        if (accountRepository.existsByCode(request.getCode())) {
            throw new DuplicateResourceException("Account with code " + request.getCode() + " already exists");
        }

        Account parent = null;
        int depth = 0;

        if (request.getParentId() != null) {
            parent = accountRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Parent account with id " + request.getParentId() + " not found"));
        } else if (request.getParentCode() != null && !request.getParentCode().isBlank()) {
            parent = accountRepository.findByCode(request.getParentCode())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Parent account with code " + request.getParentCode() + " not found"));
        }

        if (parent != null) {
            depth = parent.getDepth() + 1;

            if (depth > MAX_ACCOUNT_DEPTH) {
                throw new AccountingException(
                        "Maximum account depth of " + MAX_ACCOUNT_DEPTH + " exceeded");
            }

            if (!parent.getCurrency().equals(request.getCurrency())) {
                throw new AccountingException(
                        "Child account currency must match parent account currency");
            }

            if (!parent.getAccountType().equals(request.getAccountType())) {
                throw new AccountingException(
                        "Child account type must match parent account type");
            }
        }

        Account account = Account.builder()
                .code(request.getCode())
                .name(request.getName())
                .accountType(request.getAccountType())
                .currency(request.getCurrency())
                .parent(parent)
                .depth(depth)
                .isActive(true)
                .build();

        account = accountRepository.save(account);

        return mapToResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccount(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));
        return mapToResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccountByCode(String code) {
        Account account = accountRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with code: " + code));
        return mapToResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountBalanceResponse getAccountBalance(Long accountId, LocalDateTime asOf) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + accountId));

        BigDecimal balance;
        if (asOf != null) {
            balance = calculateHistoricalBalance(accountId, asOf);
        } else {
            balance = ledgerLineRepository.calculateAccountBalance(accountId);
            asOf = LocalDateTime.now();
        }

        return AccountBalanceResponse.builder()
                .accountId(account.getId())
                .accountCode(account.getCode())
                .accountName(account.getName())
                .accountType(account.getAccountType())
                .currency(account.getCurrency())
                .balance(balance != null ? balance : BigDecimal.ZERO)
                .asOf(asOf)
                .build();
    }

    private BigDecimal calculateHistoricalBalance(Long accountId, LocalDateTime asOf) {
        LocalDate asOfDate = asOf.toLocalDate();
        
        Optional<AccountBalanceSnapshot> snapshot = 
                snapshotRepository.findLatestSnapshotBeforeDate(accountId, asOfDate);
        
        if (snapshot.isPresent()) {
            AccountBalanceSnapshot baseSnapshot = snapshot.get();
            LocalDateTime snapshotEndOfDay = baseSnapshot.getSnapshotDate().atTime(23, 59, 59);
 
            if (!snapshotEndOfDay.isBefore(asOf)) {
                return baseSnapshot.getBalance();
            }

            BigDecimal deltaSinceSnapshot = ledgerLineRepository.calculateNetMovementBetween(
                    accountId,
                    snapshotEndOfDay,
                    asOf);

            if (deltaSinceSnapshot == null) {
                deltaSinceSnapshot = BigDecimal.ZERO;
            }

            log.debug("Using snapshot optimization for account {}. Snapshot date: {}, Snapshot balance: {}, Delta: {}",
                    accountId, baseSnapshot.getSnapshotDate(), baseSnapshot.getBalance(), deltaSinceSnapshot);

            return baseSnapshot.getBalance().add(deltaSinceSnapshot);
        }
        
        log.debug("No snapshot found for account {}, falling back to full calculation", accountId);
        return ledgerLineRepository.calculateAccountBalanceAsOf(accountId, asOf);
    }

    @Override
    @Transactional
    public void deleteAccount(Long id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + id));

        if (accountRepository.hasTransactionHistory(id)) {
            throw new AccountingException(
                    "Cannot delete account with transaction history. Account code: " + account.getCode());
        }

        accountRepository.delete(account);
    }

    private AccountResponse mapToResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .code(account.getCode())
                .name(account.getName())
                .accountType(account.getAccountType())
                .currency(account.getCurrency())
                .parentCode(account.getParent() != null ? account.getParent().getCode() : null)
                .depth(account.getDepth())
                .isActive(account.getIsActive())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }
}
