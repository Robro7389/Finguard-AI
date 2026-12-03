package com.ronak.finguard_ai.ai;

import com.ronak.finguard_ai.entity.Transaction;
import com.ronak.finguard_ai.entity.TransactionStatus;
import com.ronak.finguard_ai.repository.TransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountHistoryToolsTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AccountHistoryTools accountHistoryTools;

    @Test
    @DisplayName("countPastDisputes counts DISPUTED, REFUNDED, UNDER_REVIEW, and RESOLVED while ignoring COMPLETED and REJECTED")
    void countPastDisputes_FiltersStatusesAccurately() {
        String account = "123456789012";
        List<Transaction> history = List.of(
                Transaction.builder().status(TransactionStatus.COMPLETED).build(),
                Transaction.builder().status(TransactionStatus.REFUNDED).build(),
                Transaction.builder().status(TransactionStatus.UNDER_REVIEW).build(),
                Transaction.builder().status(TransactionStatus.RESOLVED).build(),
                Transaction.builder().status(TransactionStatus.DISPUTED).build(),
                Transaction.builder().status(TransactionStatus.REJECTED).build()
        );

        when(transactionRepository.findByAccountNumberOrderByCreatedAtDesc(account)).thenReturn(history);

        long count = accountHistoryTools.countPastDisputes(account);

        assertEquals(4L, count);
    }
}