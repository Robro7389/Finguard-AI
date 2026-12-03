package com.ronak.finguard_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResolutionRequest(
        @NotBlank(message = "Decision is required")
        @Pattern(regexp = "RESOLVED|REJECTED", message = "Decision must be RESOLVED or REJECTED")
        String decision,

        @NotBlank(message = "Analyst notes are required")
        String analystNotes
) {}