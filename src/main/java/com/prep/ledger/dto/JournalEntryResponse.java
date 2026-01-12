package com.prep.ledger.dto;

import com.prep.ledger.domain.enums.Currency;
import com.prep.ledger.domain.enums.JournalEntryStatus;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JournalEntryResponse {

    private Long id;
    private String idempotencyKey;
    private String description;
    private Currency currency;
    private JournalEntryStatus status;
    private LocalDateTime postedAt;
    private LocalDateTime createdAt;
    private List<LedgerLineResponse> lines;
    private Boolean alreadyExists;
}
