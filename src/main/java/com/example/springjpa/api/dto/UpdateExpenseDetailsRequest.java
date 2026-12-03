package com.example.springjpa.api.dto;

import jakarta.validation.constraints.Size;

public record UpdateExpenseDetailsRequest(
        @Size(max = 2000) String details
) {
}
