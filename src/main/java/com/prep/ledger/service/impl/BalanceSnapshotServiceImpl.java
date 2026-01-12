package com.prep.ledger.service.impl;

import com.prep.ledger.domain.Account;
import com.prep.ledger.domain.AccountBalanceSnapshot;
import com.prep.ledger.exception.ResourceNotFoundException;
import com.prep.ledger.repository.AccountBalanceSnapshotRepository;
import com.prep.ledger.repository.AccountRepository;
import com.prep.ledger.repository.LedgerLineRepository;
import com.prep.ledger.service.BalanceSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BalanceSnapshotServiceImpl implements BalanceSnapshotService {

    private final AccountBalanceSnapshotRepository snapshotRepository;
    private final AccountRepository accountRepository;
    private final LedgerLineRepository ledgerLineRepository;

    @Override
    @Transactional
    public void createDailySnapshots(LocalDate snapshotDate) {
        log.info("Creating daily balance snapshots for date: {}", snapshotDate);
        
        List<Account> accounts = accountRepository.findAll();
        int created = 0;
        int skipped = 0;
        
        for (Account account : accounts) {
            if (snapshotRepository.existsByAccountIdAndSnapshotDate(account.getId(), snapshotDate)) {
                skipped++;
                continue;
            }
            
            createSnapshotForAccount(account.getId(), snapshotDate);
            created++;
        }
        
        log.info("Daily snapshots completed. Created: {}, Skipped: {}", created, skipped);
    }

    @Override
    @Transactional
    public void createSnapshotForAccount(Long accountId, LocalDate snapshotDate) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found with id: " + accountId));
        
        if (snapshotRepository.existsByAccountIdAndSnapshotDate(accountId, snapshotDate)) {
            log.debug("Snapshot already exists for account {} on date {}", accountId, snapshotDate);
            return;
        }
        
        LocalDateTime endOfDay = snapshotDate.atTime(23, 59, 59);
        BigDecimal balance = ledgerLineRepository.calculateAccountBalanceAsOf(accountId, endOfDay);
        
        if (balance == null) {
            balance = BigDecimal.ZERO;
        }
        
        AccountBalanceSnapshot snapshot = AccountBalanceSnapshot.builder()
                .account(account)
                .balance(balance)
                .snapshotDate(snapshotDate)
                .build();
        
        snapshotRepository.save(snapshot);
        log.debug("Created snapshot for account {} with balance {} on date {}", 
                account.getCode(), balance, snapshotDate);
    }
}
