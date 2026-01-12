package com.prep.ledger.dto;

import com.prep.ledger.domain.enums.AccountType;
import com.prep.ledger.domain.enums.Currency;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountBalanceResponse {

    private Long accountId;
    private String accountCode;
    private String accountName;
    private AccountType accountType;
    private Currency currency;
    private BigDecimal balance;
    private LocalDateTime asOf;
}
