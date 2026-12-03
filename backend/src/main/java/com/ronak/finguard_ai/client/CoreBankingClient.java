package com.ronak.finguard_ai.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class CoreBankingClient {

    private final RestClient restClient;

    public CoreBankingClient(@Value("${core-banking.base-url}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @CircuitBreaker(name = "coreBankingCb", fallbackMethod = "settlementFallback")
    public SettlementStatusResponse checkSettlement(String transactionRef) {
        log.info("Calling external Core Banking API for ref: {}", transactionRef);
        return restClient.get()
                .uri("/core-bank/settlement/{ref}", transactionRef)
                .retrieve()
                .body(SettlementStatusResponse.class);
    }

    // Fallback signature MUST match original parameters + Throwable at the end
    public SettlementStatusResponse settlementFallback(String transactionRef, Throwable ex) {
        log.warn("Circuit Breaker fallback triggered for ref {}: {}", transactionRef, ex.getMessage());
        return new SettlementStatusResponse(
                transactionRef,
                "UNKNOWN_DOWNSTREAM_UNAVAILABLE",
                "FALLBACK-MANUAL-REVIEW"
        );
    }
}