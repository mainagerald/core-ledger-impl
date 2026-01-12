package com.prep.ledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ledger_lines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LedgerLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Journal entry is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_entry_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ledger_lines_journal_entry"))
    private JournalEntry journalEntry;

    @NotNull(message = "Account is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ledger_lines_account"))
    private Account account;

    @NotNull(message = "Debit amount is required")
    @DecimalMin(value = "0.00", message = "Debit must be >= 0")
    @Digits(integer = 17, fraction = 2, message = "Debit must have max 2 decimal places")
    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal debit = BigDecimal.ZERO;

    @NotNull(message = "Credit amount is required")
    @DecimalMin(value = "0.00", message = "Credit must be >= 0")
    @Digits(integer = 17, fraction = 2, message = "Credit must have max 2 decimal places")
    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal credit = BigDecimal.ZERO;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3)
    @Column(nullable = false, length = 3)
    private String currency;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
