package com.wallet.service;

import com.wallet.dto.WalletBalanceResponse;
import com.wallet.dto.WalletOperationRequest;
import com.wallet.exception.InsufficientFundsException;
import com.wallet.exception.WalletNotFoundException;
import com.wallet.model.OperationType;
import com.wallet.model.Wallet;
import com.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    // Handles deposit and withdrawal with concurrency safety
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void processOperation(WalletOperationRequest operationRequest) {
        UUID id = operationRequest.getWalletId();
        log.info("Starting {} operation of amount {} on wallet {}",
                operationRequest.getOperationType(),
                operationRequest.getAmount(), id);

        // Fetch wallet with a lock so no other request can touch it at the same time
        Wallet existingWallet = walletRepository.findByIdWithLock(id)
                .orElseThrow(() -> new WalletNotFoundException(id));

        boolean isDeposit = operationRequest.getOperationType() == OperationType.DEPOSIT;

        if (isDeposit) {
            // Add money to wallet
            existingWallet.setBalance(
                existingWallet.getBalance().add(operationRequest.getAmount())
            );
        } else {
            // Check if wallet has enough balance before withdrawing
            boolean hasEnoughBalance = existingWallet.getBalance()
                    .compareTo(operationRequest.getAmount()) >= 0;

            if (!hasEnoughBalance) {
                throw new InsufficientFundsException();
            }
            existingWallet.setBalance(
                existingWallet.getBalance().subtract(operationRequest.getAmount())
            );
        }

        walletRepository.save(existingWallet);
        log.info("Operation successful. Updated balance for wallet {}: {}",
                id, existingWallet.getBalance());
    }

    // Fetches the balance of a wallet - read only, no changes to DB
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        Wallet existingWallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return new WalletBalanceResponse(existingWallet.getId(), existingWallet.getBalance());
    }
}package com.wallet.service;

import com.wallet.dto.WalletBalanceResponse;
import com.wallet.dto.WalletOperationRequest;
import com.wallet.exception.InsufficientFundsException;
import com.wallet.exception.WalletNotFoundException;
import com.wallet.model.OperationType;
import com.wallet.model.Wallet;
import com.wallet.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;

    // Handles deposit and withdrawal with concurrency safety
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void processOperation(WalletOperationRequest operationRequest) {
        UUID id = operationRequest.getWalletId();
        log.info("Starting {} operation of amount {} on wallet {}",
                operationRequest.getOperationType(),
                operationRequest.getAmount(), id);

        // Fetch wallet with a lock so no other request can touch it at the same time
        Wallet existingWallet = walletRepository.findByIdWithLock(id)
                .orElseThrow(() -> new WalletNotFoundException(id));

        boolean isDeposit = operationRequest.getOperationType() == OperationType.DEPOSIT;

        if (isDeposit) {
            // Add money to wallet
            existingWallet.setBalance(
                existingWallet.getBalance().add(operationRequest.getAmount())
            );
        } else {
            // Check if wallet has enough balance before withdrawing
            boolean hasEnoughBalance = existingWallet.getBalance()
                    .compareTo(operationRequest.getAmount()) >= 0;

            if (!hasEnoughBalance) {
                throw new InsufficientFundsException();
            }
            existingWallet.setBalance(
                existingWallet.getBalance().subtract(operationRequest.getAmount())
            );
        }

        walletRepository.save(existingWallet);
        log.info("Operation successful. Updated balance for wallet {}: {}",
                id, existingWallet.getBalance());
    }

    // Fetches the balance of a wallet - read only, no changes to DB
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        Wallet existingWallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return new WalletBalanceResponse(existingWallet.getId(), existingWallet.getBalance());
    }
}