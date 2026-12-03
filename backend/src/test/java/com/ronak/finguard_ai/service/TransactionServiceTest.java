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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CoreBankingClient coreBankingClient;

    @Mock
    private DisputeAiService disputeAiService;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    @DisplayName("createTransaction generates TXN- prefix and saves as COMPLETED")
    void createTransaction_Success() {
        TransactionRequest request = new TransactionRequest("123456789012", "Zomato", new BigDecimal("350.00"));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionService.createTransaction(request);

        assertTrue(response.transactionRef().startsWith("TXN-"));
        assertEquals(TransactionStatus.COMPLETED, response.status());
        assertEquals("Zomato", response.merchantName());
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    @DisplayName("raiseDispute sets status to REFUNDED when AI decides AUTO_REFUND")
    void raiseDispute_AutoRefund_MapsToRefunded() {
        Transaction tx = buildTransaction("TXN-1001", TransactionStatus.COMPLETED, new BigDecimal("300.00"));
        when(transactionRepository.findByTransactionRef("TXN-1001")).thenReturn(Optional.of(tx));
        when(coreBankingClient.checkSettlement("TXN-1001"))
                .thenReturn(new SettlementStatusResponse("TXN-1001", "SETTLED", "Cleared"));
        when(disputeAiService.evaluateDispute(
                eq("123456789012"), eq("Zomato"), eq(new BigDecimal("300.00")), eq("Duplicate charge"), eq("SETTLED")
        )).thenReturn(new AiDisputeDecision("AUTO_REFUND", "RULE-01", "Low-value duplicate charge eligible for instant refund."));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionService.raiseDispute("TXN-1001", new DisputeRequest("Duplicate charge"));

        assertEquals(TransactionStatus.REFUNDED, response.status());
        assertTrue(response.disputeReason().contains("RULE-01"));
    }

    @Test
    @DisplayName("raiseDispute escalates to UNDER_REVIEW when AI returns ESCALATE_TO_AGENT")
    void raiseDispute_Escalate_MapsToUnderReview() {
        Transaction tx = buildTransaction("TXN-1002", TransactionStatus.COMPLETED, new BigDecimal("25000.00"));
        when(transactionRepository.findByTransactionRef("TXN-1002")).thenReturn(Optional.of(tx));
        when(coreBankingClient.checkSettlement("TXN-1002"))
                .thenReturn(new SettlementStatusResponse("TXN-1002", "SETTLED", "Cleared"));
        when(disputeAiService.evaluateDispute(any(), any(), any(), any(), any()))
                .thenReturn(new AiDisputeDecision("ESCALATE_TO_AGENT", "RULE-05", "Repeat dispute threshold reached."));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionService.raiseDispute("TXN-1002", new DisputeRequest("Unauthorized charge"));

        assertEquals(TransactionStatus.UNDER_REVIEW, response.status());
        assertTrue(response.disputeReason().contains("ESCALATE_TO_AGENT"));
    }

    @Test
    @DisplayName("raiseDispute throws IllegalStateException if transaction is not COMPLETED")
    void raiseDispute_AlreadyRefunded_ThrowsException() {
        Transaction tx = buildTransaction("TXN-1003", TransactionStatus.REFUNDED, new BigDecimal("500.00"));
        when(transactionRepository.findByTransactionRef("TXN-1003")).thenReturn(Optional.of(tx));

        assertThrows(IllegalStateException.class,
                () -> transactionService.raiseDispute("TXN-1003", new DisputeRequest("Test reason")));

        verifyNoInteractions(coreBankingClient, disputeAiService);
    }

    @Test
    @DisplayName("resolveDispute updates UNDER_REVIEW transaction to RESOLVED with analyst notes")
    void resolveDispute_ApproveRefund_Success() {
        Transaction tx = buildTransaction("TXN-1004", TransactionStatus.UNDER_REVIEW, new BigDecimal("12000.00"));
        when(transactionRepository.findByTransactionRef("TXN-1004")).thenReturn(Optional.of(tx));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        ResolutionRequest resolution = new ResolutionRequest("RESOLVED", "Verified merchant double-billing.");
        TransactionResponse response = transactionService.resolveDispute("TXN-1004", resolution);

        assertEquals(TransactionStatus.RESOLVED, response.status());
        assertEquals("Verified merchant double-billing.", response.analystNotes());
    }

    @Test
    @DisplayName("resolveDispute throws ResourceNotFoundException for unknown transactionRef")
    void resolveDispute_NotFound_ThrowsException() {
        when(transactionRepository.findByTransactionRef("TXN-MISSING")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> transactionService.resolveDispute("TXN-MISSING", new ResolutionRequest("REJECTED", "Invalid")));
    }

    private Transaction buildTransaction(String ref, TransactionStatus status, BigDecimal amount) {
        return Transaction.builder()
                .transactionRef(ref)
                .accountNumber("123456789012")
                .merchantName("Zomato")
                .amount(amount)
                .status(status)
                .createdAt(LocalDateTime.now())
                .build();
    }
}