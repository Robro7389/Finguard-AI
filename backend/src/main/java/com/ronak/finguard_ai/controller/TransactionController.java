package com.ronak.finguard_ai.controller;

import com.ronak.finguard_ai.dto.DisputeRequest;
import com.ronak.finguard_ai.dto.ResolutionRequest;
import com.ronak.finguard_ai.dto.TransactionRequest;
import com.ronak.finguard_ai.dto.TransactionResponse;
import com.ronak.finguard_ai.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.createTransaction(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/account/{accountNumber}")
    public ResponseEntity<List<TransactionResponse>> getByAccount(@PathVariable String accountNumber) {
        return ResponseEntity.ok(transactionService.getTransactionsByAccount(accountNumber));
    }

    @PostMapping("/{transactionRef}/dispute")
    public ResponseEntity<TransactionResponse> raiseDispute(
            @PathVariable String transactionRef,
            @Valid @RequestBody DisputeRequest request) {
        return ResponseEntity.ok(transactionService.raiseDispute(transactionRef, request));
    }

    @PostMapping("/test-error")
    public ResponseEntity<TransactionResponse> createFailingTestTransaction(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionService.createFailingTestTransaction(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/escalated")
    public ResponseEntity<List<TransactionResponse>> getEscalatedDisputes() {
        return ResponseEntity.ok(transactionService.getEscalatedDisputes());
    }

    @PutMapping("/{transactionRef}/resolve")
    public ResponseEntity<TransactionResponse> resolveDispute(
            @PathVariable String transactionRef,
            @Valid @RequestBody ResolutionRequest request) {
        return ResponseEntity.ok(transactionService.resolveDispute(transactionRef, request));
    }
}