package com.prep.ledger.repository;

import com.prep.ledger.domain.LedgerLine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LedgerLineRepository extends JpaRepository<LedgerLine, Long> {

    Page<LedgerLine> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    @Query("SELECT ll FROM LedgerLine ll " +
           "WHERE ll.account.id = :accountId " +
           "AND ll.createdAt <= :asOf " +
           "ORDER BY ll.createdAt DESC")
    Page<LedgerLine> findByAccountIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            @Param("accountId") Long accountId,
            @Param("asOf") LocalDateTime asOf,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(ll.debit), 0) - COALESCE(SUM(ll.credit), 0) " +
           "FROM LedgerLine ll " +
           "WHERE ll.account.id = :accountId " +
           "AND ll.journalEntry.status = 'POSTED'")
    BigDecimal calculateAccountBalance(@Param("accountId") Long accountId);

    @Query("SELECT COALESCE(SUM(ll.debit), 0) - COALESCE(SUM(ll.credit), 0) " +
           "FROM LedgerLine ll " +
           "WHERE ll.account.id = :accountId " +
           "AND ll.createdAt <= :asOf " +
           "AND ll.journalEntry.status = 'POSTED'")
    BigDecimal calculateAccountBalanceAsOf(
            @Param("accountId") Long accountId,
            @Param("asOf") LocalDateTime asOf);

    @Query("SELECT COALESCE(SUM(ll.debit), 0) - COALESCE(SUM(ll.credit), 0) " +
           "FROM LedgerLine ll " +
           "WHERE ll.account.id = :accountId " +
           "AND ll.createdAt > :fromExclusive " +
           "AND ll.createdAt <= :toInclusive " +
           "AND ll.journalEntry.status = 'POSTED'")
    BigDecimal calculateNetMovementBetween(
            @Param("accountId") Long accountId,
            @Param("fromExclusive") LocalDateTime fromExclusive,
            @Param("toInclusive") LocalDateTime toInclusive);

    @Query("SELECT ll.account.accountType as accountType, " +
           "COALESCE(SUM(ll.debit), 0) as totalDebit, " +
           "COALESCE(SUM(ll.credit), 0) as totalCredit " +
           "FROM LedgerLine ll " +
           "WHERE ll.journalEntry.status = 'POSTED' " +
           "GROUP BY ll.account.accountType")
    List<Object[]> calculateTrialBalance();
}
