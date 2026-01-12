package com.prep.ledger.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisburseLoanRequest {

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255)
    private String idempotencyKey;

    @NotBlank(message = "Cash account code is required")
    private String cashAccountCode;

    @NotBlank(message = "Loans receivable account code is required")
    private String loansReceivableAccountCode;

    private String feeIncomeAccountCode;

    @DecimalMin(value = "0.00")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal originationFee;
}
