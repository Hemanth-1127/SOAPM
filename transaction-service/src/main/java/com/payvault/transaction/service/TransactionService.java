package com.payvault.transaction.service;

import com.payvault.transaction.client.UserClient;
import com.payvault.transaction.client.WalletClient;
import com.payvault.transaction.dto.TransferRequest;
import com.payvault.transaction.entity.Transaction;
import com.payvault.transaction.repository.TransactionRepository;

import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class TransactionService {

	private final TransactionRepository transactionRepository;
	private final UserClient userClient;
	private final WalletClient walletClient;
	private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;
	private final Retry walletRetry;

	public TransactionService(TransactionRepository transactionRepository, UserClient userClient,
			WalletClient walletClient, CircuitBreakerFactory<?, ?> circuitBreakerFactory) {

		this.transactionRepository = transactionRepository;
		this.userClient = userClient;
		this.walletClient = walletClient;
		this.circuitBreakerFactory = circuitBreakerFactory;

		// Retry configuration
		RetryConfig retryConfig = RetryConfig.custom().maxAttempts(3).waitDuration(Duration.ofSeconds(1))
				.retryExceptions(Exception.class).build();

		RetryRegistry retryRegistry = RetryRegistry.of(retryConfig);

		this.walletRetry = retryRegistry.retry("walletService");
	}

	// =========================================================
	// MONEY TRANSFER
	// =========================================================

	public Transaction transfer(TransferRequest request) {

		// Validate request
		if (request.getSenderId() == null || request.getReceiverId() == null || request.getAmount() == null) {

			throw new RuntimeException("Invalid transfer request");
		}

		// Validate amount
		if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {

			throw new RuntimeException("Amount must be greater than zero");
		}

		// Sender and receiver cannot be same
		if (request.getSenderId().equals(request.getReceiverId())) {

			throw new RuntimeException("Sender and receiver cannot be same");
		}

		// =====================================================
		// VERIFY USERS
		// =====================================================

		userClient.getUser(request.getSenderId());

		userClient.getUser(request.getReceiverId());

		Map<String, BigDecimal> amount = Map.of("amount", request.getAmount());

		// =====================================================
		// DEBIT SENDER
		// =====================================================

		walletDebit(request.getSenderId(), amount);

		try {

			// =================================================
			// CREDIT RECEIVER
			// =================================================

			walletCredit(request.getReceiverId(), amount);

			// =================================================
			// SAVE SUCCESS TRANSACTION
			// =================================================

			Transaction transaction = new Transaction();

			transaction.setSenderId(request.getSenderId());

			transaction.setReceiverId(request.getReceiverId());

			transaction.setAmount(request.getAmount());

			transaction.setStatus("SUCCESS");

			return transactionRepository.save(transaction);

		} catch (Exception e) {

			// =================================================
			// COMPENSATING ACTION
			// Return money to sender
			// =================================================

			try {

				walletCredit(request.getSenderId(), amount);

			} catch (Exception ignored) {

				System.out.println(">>> Compensation failed: " + "Could not return money to sender.");
			}

			// =================================================
			// SAVE FAILED TRANSACTION
			// =================================================

			Transaction transaction = new Transaction();

			transaction.setSenderId(request.getSenderId());

			transaction.setReceiverId(request.getReceiverId());

			transaction.setAmount(request.getAmount());

			transaction.setStatus("FAILED");

			return transactionRepository.save(transaction);
		}
	}

	// =========================================================
	// CIRCUIT BREAKER - WALLET DEBIT
	// =========================================================

	public Object walletDebit(Long userId, Map<String, BigDecimal> amount) {

		return circuitBreakerFactory.create("walletService").run(() -> {

			Supplier<Object> retrySupplier = Retry.decorateSupplier(walletRetry, () -> {

				System.out.println(">>> Trying Wallet Debit...");

				return walletClient.debit(userId, amount);
			});

			return retrySupplier.get();
		},

				throwable -> {

					System.out.println(">>> CIRCUIT BREAKER FALLBACK: " + "Wallet debit failed");

					throw new RuntimeException("Wallet Service is currently unavailable. " + "Debit operation failed.");
				});
	}

	// =========================================================
	// CIRCUIT BREAKER - WALLET CREDIT
	// =========================================================

	public Object walletCredit(Long userId, Map<String, BigDecimal> amount) {

		return circuitBreakerFactory.create("walletService").run(() -> {

			Supplier<Object> retrySupplier = Retry.decorateSupplier(walletRetry, () -> {

				System.out.println(">>> Trying Wallet Credit...");

				return walletClient.credit(userId, amount);
			});

			return retrySupplier.get();
		},

				throwable -> {

					System.out.println(">>> CIRCUIT BREAKER FALLBACK: " + "Wallet credit failed");

					throw new RuntimeException(
							"Wallet Service is currently unavailable. " + "Credit operation failed.");
				});
	}

	// =========================================================
	// TRANSACTION HISTORY
	// =========================================================

	public List<Transaction> getUserTransactions(Long userId) {

		return transactionRepository.findBySenderIdOrReceiverId(userId, userId);
	}

	// =========================================================
	// GET TRANSACTION BY ID
	// =========================================================

	public Transaction getTransaction(Long id) {

		return transactionRepository.findById(id).orElseThrow(() -> new RuntimeException("Transaction not found"));
	}
}