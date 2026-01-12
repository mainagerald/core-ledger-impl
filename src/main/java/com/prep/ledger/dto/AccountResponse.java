package com.prep.ledger.dto;

import com.prep.ledger.domain.enums.AccountType;
import com.prep.ledger.domain.enums.Currency;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountResponse {

    private Long id;
    private String code;
    private String name;
    private AccountType accountType;
    private Currency currency;
    private String parentCode;
    private Integer depth;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
