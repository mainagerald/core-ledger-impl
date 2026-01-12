package com.prep.ledger.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepayLoanRequest {

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255)
    private String idempotencyKey;

    @NotNull(message = "Principal amount is required")
    @DecimalMin(value = "0.00")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal principalAmount;

    @NotNull(message = "Interest amount is required")
    @DecimalMin(value = "0.00")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal interestAmount;

    @NotBlank(message = "Cash account code is required")
    private String cashAccountCode;

    @NotBlank(message = "Loans receivable account code is required")
    private String loansReceivableAccountCode;

    @NotBlank(message = "Interest income account code is required")
    private String interestIncomeAccountCode;
}
