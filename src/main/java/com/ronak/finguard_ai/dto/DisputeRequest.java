package com.ronak.finguard_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DisputeRequest(
        @NotBlank(message = "Dispute reason is required")
        @Size(min = 10, max = 500, message = "Dispute reason must be between 10 and 500 characters")
        String reason
) {}