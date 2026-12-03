package com.ronak.finguard_ai.ai;

import com.ronak.finguard_ai.entity.TransactionStatus;
import com.ronak.finguard_ai.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountHistoryTools {

    private final TransactionRepository transactionRepository;

    @Tool(description = "Checks how many previous disputes or refunds a bank account already has")
    public long countPastDisputes(
            @ToolParam(description = "12-digit customer bank account number") String accountNumber) {
        log.info("AI TOOL CALLED -> Checking past disputes for account: {}", accountNumber);

        return transactionRepository.findByAccountNumberOrderByCreatedAtDesc(accountNumber)
                .stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.DISPUTED
                        || tx.getStatus() == TransactionStatus.REFUNDED
                        || tx.getStatus() == TransactionStatus.UNDER_REVIEW
                        || tx.getStatus() == TransactionStatus.RESOLVED)
                .count();
    }
}