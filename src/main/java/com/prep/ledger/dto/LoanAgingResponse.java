package com.prep.ledger.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanAgingResponse {

    private List<AgingBucket> buckets;
    private Long totalLoans;
    private BigDecimal totalOutstanding;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AgingBucket {
        private String category;
        private Integer minDays;
        private Integer maxDays;
        private Long loanCount;
        private BigDecimal totalAmount;
    }
}
