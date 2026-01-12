package com.prep.ledger.service;

import java.time.LocalDate;

public interface BalanceSnapshotService {
    
    void createDailySnapshots(LocalDate snapshotDate);
    
    void createSnapshotForAccount(Long accountId, LocalDate snapshotDate);
}
