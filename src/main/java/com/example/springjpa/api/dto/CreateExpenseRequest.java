package com.example.springjpa.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateExpenseRequest(
        @NotNull @Positive Long amountCents,
        @Size(max = 240) String description,
        @Size(max = 2000) String details,
        @NotNull LocalDate spentOn
) {
    public CreateExpenseRequest(Long amountCents, String description, LocalDate spentOn) {
        this(amountCents, description, null, spentOn);
    }
}
