package com.prep.ledger.scheduler;

import com.prep.ledger.service.BalanceSnapshotService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@Slf4j
public class BalanceSnapshotScheduler {

    private final BalanceSnapshotService balanceSnapshotService;

    @Scheduled(cron = "0 0 1 * * *")
    public void createDailySnapshots() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("Starting scheduled daily balance snapshot creation for date: {}", yesterday);
        
        try {
            balanceSnapshotService.createDailySnapshots(yesterday);
            log.info("Completed scheduled daily balance snapshot creation");
        } catch (Exception e) {
            log.error("Error creating daily balance snapshots", e);
        }
    }
}
