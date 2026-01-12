package com.prep.ledger.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateLoanRequest {

    @NotBlank(message = "Loan number is required")
    @Size(max = 50)
    private String loanNumber;

    @NotBlank(message = "Borrower ID is required")
    @Size(max = 100)
    private String borrowerId;

    @NotNull(message = "Principal amount is required")
    @DecimalMin(value = "0.01", message = "Principal must be > 0")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal principalAmount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3)
    private String currency;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.00")
    @DecimalMax(value = "100.00")
    @Digits(integer = 3, fraction = 2)
    private BigDecimal interestRate;

    @NotNull(message = "Due date is required")
    private LocalDate dueDate;
}
