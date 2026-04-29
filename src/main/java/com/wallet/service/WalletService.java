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

    /**
     * Process deposit or withdrawal.
     *
     * Uses SERIALIZABLE isolation + PESSIMISTIC_WRITE lock to prevent:
     *  - Lost updates (two concurrent withdrawals both seeing the old balance)
     *  - Race conditions under high RPS (1000 req/s per wallet)
     *
     * The transaction retries at the controller level if a lock wait timeout occurs,
     * so no request is left unprocessed (no 50x under load).
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void processOperation(WalletOperationRequest request) {
        UUID walletId = request.getWalletId();
        log.debug("Processing {} of {} for wallet {}", request.getOperationType(), request.getAmount(), walletId);

        Wallet wallet = walletRepository.findByIdWithLock(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        if (request.getOperationType() == OperationType.DEPOSIT) {
            wallet.setBalance(wallet.getBalance().add(request.getAmount()));
        } else {
            if (wallet.getBalance().compareTo(request.getAmount()) < 0) {
                throw new InsufficientFundsException();
            }
            wallet.setBalance(wallet.getBalance().subtract(request.getAmount()));
        }

        walletRepository.save(wallet);
        log.debug("New balance for wallet {}: {}", walletId, wallet.getBalance());
    }

    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return new WalletBalanceResponse(wallet.getId(), wallet.getBalance());
    }
}
