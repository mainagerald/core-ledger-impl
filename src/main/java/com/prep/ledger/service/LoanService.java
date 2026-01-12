package com.prep.ledger.service;

import com.prep.ledger.dto.*;

public interface LoanService {

    LoanResponse createLoan(CreateLoanRequest request);

    LoanResponse disburseLoan(Long loanId, DisburseLoanRequest request);

    LoanResponse repayLoan(Long loanId, RepayLoanRequest request);

    LoanResponse writeOffLoan(Long loanId, String idempotencyKey);

    LoanResponse getLoan(Long id);

    LoanResponse getLoanByNumber(String loanNumber);
}
