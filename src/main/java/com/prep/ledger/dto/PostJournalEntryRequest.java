package com.prep.ledger.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostJournalEntryRequest {

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 255)
    private String idempotencyKey;

    @NotBlank(message = "Description is required")
    @Size(max = 500)
    private String description;

    @NotNull(message = "Entries are required")
    @Size(min = 2, message = "At least 2 entries required for double-entry")
    @Valid
    private List<JournalEntryLineRequest> entries;
}
