package com.payvault.transaction.service;

import com.payvault.transaction.client.WalletClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class WalletCommunicationService {

    private final WalletClient walletClient;

    public WalletCommunicationService(
            WalletClient walletClient) {

        this.walletClient = walletClient;
    }

    @CircuitBreaker(
            name = "walletService",
            fallbackMethod = "debitFallback"
    )
    public Object debit(
            Long userId,
            Map<String, BigDecimal> request) {

        return walletClient.debit(userId, request);
    }

    public Object debitFallback(
            Long userId,
            Map<String, BigDecimal> request,
            Throwable throwable) {

        throw new RuntimeException(
                "Wallet Service is temporarily unavailable"
        );
    }
}