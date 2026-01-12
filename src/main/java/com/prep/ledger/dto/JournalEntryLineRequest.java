package com.prep.ledger.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JournalEntryLineRequest {

    @NotBlank(message = "Account code is required")
    private String accountCode;

    @NotNull(message = "Debit amount is required")
    @DecimalMin(value = "0.00", message = "Debit must be >= 0")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal debit;

    @NotNull(message = "Credit amount is required")
    @DecimalMin(value = "0.00", message = "Credit must be >= 0")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal credit;
}
