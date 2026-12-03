package com.ronak.finguard_ai.client;

public record SettlementStatusResponse(
        String transactionRef,
        String settlementState,
        String networkReference
) {}