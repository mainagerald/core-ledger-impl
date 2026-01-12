package com.prep.ledger.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "ledger")
@Data
public class LedgerProperties {

    private AccountCodes accountCodes = new AccountCodes();

    @Data
    public static class AccountCodes {
        private String loansReceivable = "1200";
        private String loanOriginationFeeReceivable = "1300";
        private String badDebtExpense = "5100";
        private String feeIncome = "4200";
    }
}
