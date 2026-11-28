package com.payvault.transaction.controller;

import com.payvault.transaction.dto.TransferRequest;
import com.payvault.transaction.entity.Transaction;
import com.payvault.transaction.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(
            TransactionService transactionService) {

        this.transactionService = transactionService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<Transaction> transfer(
            @RequestBody TransferRequest request) {

        return ResponseEntity.ok(
                transactionService.transfer(request)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransaction(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                transactionService.getTransaction(id)
        );
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Transaction>>
    getUserTransactions(
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                transactionService
                        .getUserTransactions(userId)
        );
    }
}