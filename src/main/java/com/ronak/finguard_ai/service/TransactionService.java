package com.ronak.finguard_ai.service;

import com.ronak.finguard_ai.client.CoreBankingClient;
import com.ronak.finguard_ai.client.SettlementStatusResponse;
import com.ronak.finguard_ai.dto.DisputeRequest;
import com.ronak.finguard_ai.dto.TransactionRequest;
import com.ronak.finguard_ai.dto.TransactionResponse;
import com.ronak.finguard_ai.entity.Transaction;
import com.ronak.finguard_ai.entity.TransactionStatus;
import com.ronak.finguard_ai.exception.ResourceNotFoundException;
import com.ronak.finguard_ai.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CoreBankingClient coreBankingClient;

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request) {
        String ref = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return saveTransactionWithRef(request, ref);
    }

    // Helper method to generate a TXN-ERR reference so we can test Circuit Breaker failures
    @Transactional
    public TransactionResponse createFailingTestTransaction(TransactionRequest request) {
        String ref = "TXN-ERR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return saveTransactionWithRef(request, ref);
    }

    private TransactionResponse saveTransactionWithRef(TransactionRequest request, String ref) {
        Transaction transaction = Transaction.builder()
                .transactionRef(ref)
                .accountNumber(request.accountNumber())
                .merchantName(request.merchantName())
                .amount(request.amount())
                .status(TransactionStatus.COMPLETED)
                .build();

        return mapToResponse(transactionRepository.save(transaction));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByAccount(String accountNumber) {
        return transactionRepository.findByAccountNumberOrderByCreatedAtDesc(accountNumber)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse raiseDispute(String transactionRef, DisputeRequest request) {
        Transaction transaction = transactionRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionRef));

        if (transaction.getStatus() != TransactionStatus.COMPLETED) {
            throw new IllegalStateException("Only COMPLETED transactions can be disputed. Current status: " + transaction.getStatus());
        }

        // Call external Core Banking API (protected by Resilience4j Circuit Breaker)
        SettlementStatusResponse settlement = coreBankingClient.checkSettlement(transactionRef);
        log.info("Core Banking reply for {} -> state: {}, networkRef: {}",
                transactionRef, settlement.settlementState(), settlement.networkReference());

        // If external bank server failed and fallback ran, move to UNDER_REVIEW instead of crashing
        if ("UNKNOWN_DOWNSTREAM_UNAVAILABLE".equals(settlement.settlementState())) {
            transaction.setStatus(TransactionStatus.UNDER_REVIEW);
            transaction.setDisputeReason(request.reason() + " [Queued: Core Bank Offline]");
        } else {
            transaction.setStatus(TransactionStatus.DISPUTED);
            transaction.setDisputeReason(request.reason() + " [Verified: " + settlement.networkReference() + "]");
        }

        return mapToResponse(transactionRepository.save(transaction));
    }

    private TransactionResponse mapToResponse(Transaction tx) {
        return new TransactionResponse(
                tx.getTransactionRef(),
                tx.getAccountNumber(),
                tx.getMerchantName(),
                tx.getAmount(),
                tx.getStatus(),
                tx.getDisputeReason(),
                tx.getCreatedAt()
        );
    }
}