package com.prep.ledger.repository;

import com.prep.ledger.domain.Loan;
import com.prep.ledger.domain.enums.LoanStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoanRepository extends JpaRepository<Loan, Long> {

    Optional<Loan> findByLoanNumber(String loanNumber);

    boolean existsByLoanNumber(String loanNumber);

    List<Loan> findByBorrowerId(String borrowerId);

    List<Loan> findByStatus(LoanStatus status);

    @Query("SELECT l FROM Loan l " +
           "WHERE l.status IN ('ACTIVE', 'DEFAULTED') " +
           "AND l.dueDate < :currentDate " +
           "ORDER BY l.dueDate ASC")
    List<Loan> findOverdueLoans(@Param("currentDate") LocalDate currentDate);

    @Query("SELECT l FROM Loan l " +
           "WHERE l.status = 'ACTIVE' " +
           "AND l.dueDate BETWEEN :startDate AND :endDate")
    List<Loan> findLoansDueBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
