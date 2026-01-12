package com.prep.ledger.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import com.prep.ledger.domain.enums.Currency;
import com.prep.ledger.domain.enums.JournalEntryStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "journal_entries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255)
    @Column(name = "idempotency_key", unique = true, nullable = false)
    private String idempotencyKey;

    @NotBlank(message = "Description is required")
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Currency currency;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private JournalEntryStatus status = JournalEntryStatus.POSTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversed_by_id", foreignKey = @ForeignKey(name = "fk_journal_entries_reversed_by"))
    private JournalEntry reversedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reverses_id", foreignKey = @ForeignKey(name = "fk_journal_entries_reverses"))
    private JournalEntry reverses;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(name = "posted_at", nullable = false)
    @Builder.Default
    private LocalDateTime postedAt = LocalDateTime.now();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "journalEntry", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LedgerLine> lines = new ArrayList<>();

    public void addLine(LedgerLine line) {
        lines.add(line);
        line.setJournalEntry(this);
    }
}
