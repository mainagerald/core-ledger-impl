package com.prep.ledger.service;

import com.prep.ledger.dto.*;

public interface ReportingService {

    TrialBalanceResponse getTrialBalance();

    BalanceSheetResponse getBalanceSheet();

    TransactionHistoryResponse getAccountTransactionHistory(Long accountId, Integer page, Integer size);

    LoanAgingResponse getLoanAgingReport();
}
