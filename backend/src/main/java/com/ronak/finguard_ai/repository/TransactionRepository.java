package com.ronak.finguard_ai.repository;

import com.ronak.finguard_ai.entity.Transaction;
import com.ronak.finguard_ai.entity.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByTransactionRef(String transactionRef);
    List<Transaction> findByAccountNumberOrderByCreatedAtDesc(String accountNumber);
    List<Transaction> findByStatusInOrderByCreatedAtDesc(List<TransactionStatus> statuses);
}