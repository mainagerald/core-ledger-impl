package com.prep.ledger.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionHistoryResponse {

    private List<TransactionHistoryEntry> transactions;
    private Integer page;
    private Integer size;
    private Long totalElements;
    private Integer totalPages;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TransactionHistoryEntry {
        private Long journalEntryId;
        private String description;
        private BigDecimal debit;
        private BigDecimal credit;
        private BigDecimal runningBalance;
        private LocalDateTime transactionDate;
    }
}
