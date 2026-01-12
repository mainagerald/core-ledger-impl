package com.prep.ledger.dto;

import com.prep.ledger.domain.enums.AccountType;
import com.prep.ledger.domain.enums.Currency;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateAccountRequest {

    @NotBlank(message = "Account code is required")
    @Size(max = 50)
    private String code;

    @NotBlank(message = "Account name is required")
    @Size(max = 255)
    private String name;

    @NotNull(message = "Account type is required")
    private AccountType accountType;

    @NotNull(message = "Currency is required")
    private Currency currency;

    private String parentCode;
    
    private Long parentId;
}
