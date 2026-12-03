package com.ronak.finguard_ai.service;

import com.ronak.finguard_ai.ai.AiDisputeDecision;
import com.ronak.finguard_ai.ai.DisputeAiService;
import com.ronak.finguard_ai.client.CoreBankingClient;
import com.ronak.finguard_ai.client.SettlementStatusResponse;
import com.ronak.finguard_ai.dto.DisputeRequest;
import com.ronak.finguard_ai.dto.ResolutionRequest;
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
    private final DisputeAiService disputeAiService;

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request) {
        String ref = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return saveTransactionWithRef(request, ref);
    }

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
    @Transactional(readOnly = true)
    public List<TransactionResponse> getEscalatedDisputes() {
        List<TransactionStatus> queueStatuses = List.of(
                TransactionStatus.UNDER_REVIEW,
                TransactionStatus.RESOLVED,
                TransactionStatus.REJECTED
        );
        return transactionRepository.findByStatusInOrderByCreatedAtDesc(queueStatuses)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public TransactionResponse resolveDispute(String transactionRef, ResolutionRequest request) {
        Transaction tx = transactionRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionRef));

        if (tx.getStatus() != TransactionStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Only UNDER_REVIEW disputes can be resolved by an analyst. Current status: " + tx.getStatus());
        }

        tx.setStatus(TransactionStatus.valueOf(request.decision()));
        tx.setAnalystNotes(request.analystNotes());
        return mapToResponse(transactionRepository.save(tx));
    }

    @Transactional
    public TransactionResponse raiseDispute(String transactionRef, DisputeRequest request) {
        Transaction transaction = transactionRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionRef));

        if (transaction.getStatus() != TransactionStatus.COMPLETED) {
            throw new IllegalStateException("Only COMPLETED transactions can be disputed. Current status: " + transaction.getStatus());
        }

        // 1. Check external Core Banking API (protected by Resilience4j Circuit Breaker)
        SettlementStatusResponse settlement = coreBankingClient.checkSettlement(transactionRef);

        // 2. Ask Spring AI + Groq to evaluate the dispute against bank policy rules
        AiDisputeDecision aiDecision = disputeAiService.evaluateDispute(
                transaction.getAccountNumber(),
                transaction.getMerchantName(),
                transaction.getAmount(),
                request.reason(),
                settlement.settlementState()
        );
        log.info("AI Verdict for {} -> decision: {}, rule: {}",
                transactionRef, aiDecision.decision(), aiDecision.policyRuleUsed());

        // 3. Map AI's structured decision to our database status
        TransactionStatus finalStatus = switch (aiDecision.decision()) {
            case "AUTO_REFUND" -> TransactionStatus.REFUNDED;
            case "REJECT" -> TransactionStatus.REJECTED;
            default -> TransactionStatus.UNDER_REVIEW;
        };

        transaction.setStatus(finalStatus);
        transaction.setDisputeReason(
                request.reason() + " | AI [" + aiDecision.decision() + " - " + aiDecision.policyRuleUsed() + "]: " + aiDecision.explanation()
        );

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
                tx.getAnalystNotes(),
                tx.getCreatedAt()
        );
    }
}