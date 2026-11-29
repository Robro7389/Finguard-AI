package com.ronak.finguard_ai.service;

import com.ronak.finguard_ai.dto.DisputeRequest;
import com.ronak.finguard_ai.dto.TransactionRequest;
import com.ronak.finguard_ai.dto.TransactionResponse;
import com.ronak.finguard_ai.entity.Transaction;
import com.ronak.finguard_ai.entity.TransactionStatus;
import com.ronak.finguard_ai.exception.ResourceNotFoundException;
import com.ronak.finguard_ai.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request) {
        String ref = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Transaction transaction = Transaction.builder()
                .transactionRef(ref)
                .accountNumber(request.accountNumber())
                .merchantName(request.merchantName())
                .amount(request.amount())
                .status(TransactionStatus.COMPLETED)
                .build();

        Transaction saved = transactionRepository.save(transaction);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByAccount(String accountNumber) {
        return transactionRepository.findByAccountNumberOrderByCreatedAtDesc(accountNumber)
                .stream()
                .map(this::mapToResponse) // Java 8 Streams + Method Reference
                .toList();
    }

    @Transactional
    public TransactionResponse raiseDispute(String transactionRef, DisputeRequest request) {
        Transaction transaction = transactionRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + transactionRef));

        if (transaction.getStatus() != TransactionStatus.COMPLETED) {
            throw new IllegalStateException("Only COMPLETED transactions can be disputed. Current status: " + transaction.getStatus());
        }

        transaction.setStatus(TransactionStatus.DISPUTED);
        transaction.setDisputeReason(request.reason());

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