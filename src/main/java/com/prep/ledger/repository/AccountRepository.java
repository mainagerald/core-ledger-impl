package com.prep.ledger.repository;

import com.prep.ledger.domain.Account;
import com.prep.ledger.domain.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByCode(String code);

    boolean existsByCode(String code);

    List<Account> findByAccountType(AccountType accountType);

    List<Account> findByParentId(Long parentId);

    @Query("SELECT CASE WHEN COUNT(ll) > 0 THEN true ELSE false END " +
           "FROM LedgerLine ll WHERE ll.account.id = :accountId")
    boolean hasTransactionHistory(@Param("accountId") Long accountId);
}
