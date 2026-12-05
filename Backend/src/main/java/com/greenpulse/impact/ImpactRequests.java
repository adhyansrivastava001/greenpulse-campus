package com.greenpulse.impact;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class ImpactRequests {
    private ImpactRequests() {
    }

    public record LogAction(
            @NotBlank @Size(max = 50) String actionId,
            @Min(1) @Max(100) int quantity,
            @NotNull LocalDate date,
            @Size(max = 240) String note
    ) {
    }
}
