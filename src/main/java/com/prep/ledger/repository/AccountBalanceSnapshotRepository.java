package com.prep.ledger.repository;

import com.prep.ledger.domain.AccountBalanceSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface AccountBalanceSnapshotRepository extends JpaRepository<AccountBalanceSnapshot, Long> {

    @Query("SELECT abs FROM AccountBalanceSnapshot abs " +
           "WHERE abs.account.id = :accountId " +
           "AND abs.snapshotDate <= :asOfDate " +
           "ORDER BY abs.snapshotDate DESC")
    Optional<AccountBalanceSnapshot> findLatestSnapshotBeforeDate(
            @Param("accountId") Long accountId,
            @Param("asOfDate") LocalDate asOfDate);

    Optional<AccountBalanceSnapshot> findByAccountIdAndSnapshotDate(Long accountId, LocalDate snapshotDate);

    boolean existsByAccountIdAndSnapshotDate(Long accountId, LocalDate snapshotDate);
}
