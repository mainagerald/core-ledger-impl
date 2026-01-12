package com.prep.ledger.dto;

import com.prep.ledger.domain.enums.AccountType;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrialBalanceResponse {

    private List<TrialBalanceEntry> entries;
    private BigDecimal totalDebits;
    private BigDecimal totalCredits;
    private Boolean balanced;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TrialBalanceEntry {
        private AccountType accountType;
        private BigDecimal totalDebit;
        private BigDecimal totalCredit;
        private BigDecimal balance;
    }
}
