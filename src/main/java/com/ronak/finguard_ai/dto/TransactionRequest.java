package com.ronak.finguard_ai.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TransactionRequest(
        @NotBlank(message = "Account number is required")
        @Pattern(regexp = "^[0-9]{10,16}$", message = "Account number must be 10 to 16 digits")
        String accountNumber,

        @NotBlank(message = "Merchant name is required")
        String merchantName,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        BigDecimal amount
) {}