package com.payvault.transaction.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@FeignClient(name = "wallet-service")
public interface WalletClient {

    @GetMapping("/wallets/{userId}")
    Object getWallet(
            @PathVariable("userId") Long userId
    );

    @PutMapping("/wallets/{userId}/debit")
    Object debit(
            @PathVariable("userId") Long userId,
            @RequestBody Map<String, BigDecimal> request
    );

    @PutMapping("/wallets/{userId}/credit")
    Object credit(
            @PathVariable("userId") Long userId,
            @RequestBody Map<String, BigDecimal> request
    );
}