package com.prep.ledger.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.prep.ledger.domain.enums.LoanStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanResponse {

    private Long id;
    private String loanNumber;
    private String borrowerId;
    private BigDecimal principalAmount;
    private String currency;
    private BigDecimal interestRate;
    private LoanStatus status;
    private LocalDate disbursementDate;
    private LocalDate dueDate;
    private Long disbursementJournalEntryId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
