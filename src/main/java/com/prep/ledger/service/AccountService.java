package com.prep.ledger.service;

import com.prep.ledger.dto.AccountBalanceResponse;
import com.prep.ledger.dto.AccountResponse;
import com.prep.ledger.dto.CreateAccountRequest;

import java.time.LocalDateTime;

public interface AccountService {

    AccountResponse createAccount(CreateAccountRequest request);

    AccountResponse getAccount(Long id);

    AccountResponse getAccountByCode(String code);

    AccountBalanceResponse getAccountBalance(Long accountId, LocalDateTime asOf);

    void deleteAccount(Long id);
}
