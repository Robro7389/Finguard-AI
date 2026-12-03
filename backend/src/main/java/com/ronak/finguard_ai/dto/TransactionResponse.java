package com.ronak.finguard_ai.dto;

import com.ronak.finguard_ai.entity.TransactionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        String transactionRef,
        String accountNumber,
        String merchantName,
        BigDecimal amount,
        TransactionStatus status,
        String disputeReason,
        String analystNotes,
        LocalDateTime createdAt
) {}