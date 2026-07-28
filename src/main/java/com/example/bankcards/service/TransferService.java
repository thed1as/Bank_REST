package com.example.bankcards.service;

import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.repository.CardRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {
    private final CardRepository cardRepository;
    private final UserService userService;

    @Transactional
    public void transfer(TransferRequest req) {
        if(req.getFrom().equals(req.getTo())) {
            throw new IllegalArgumentException("It is not possible to transfer to the same card");
        }

        UUID userId = userService.getCurrentUserId();

        UUID fromId = req.getFrom();
        UUID toId = req.getTo();

        UUID firstLockId;
        UUID secondLockId;

        if(fromId.compareTo(toId) < 0) {
            firstLockId = fromId;
            secondLockId = toId;
        } else {
            firstLockId = toId;
            secondLockId = fromId;
        }

        Card firstCard = cardRepository.findByIdForUpdate(firstLockId).
                orElseThrow(() -> new EntityNotFoundException("from card not found"));
        Card secondCard = cardRepository.findByIdForUpdate(secondLockId)
                .orElseThrow(() -> new EntityNotFoundException("to card not found"));

        Card fromCard = fromId.equals(firstLockId) ? firstCard : secondCard;
        Card toCard = toId.equals(firstLockId) ? firstCard : secondCard;

        validateTransferAllowed(fromCard, toCard, req.getAmount(), userId);

        fromCard.setBalance(fromCard.getBalance().subtract(req.getAmount()));
        toCard.setBalance(toCard.getBalance().add(req.getAmount()));
    }

    private void validateTransferAllowed(Card from, Card to, BigDecimal amount, UUID userId) {
        if(!from.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("The card used for the charge does not belong to you");
        }

        if(from.getStatus() != Status.ACTIVE) {
            throw new IllegalStateException("The card used for the charge is blocked or inactive.");
        }
        if(to.getStatus() != Status.ACTIVE) {
            throw new IllegalStateException("The card used for the deposit is blocked or inactive.");
        }

        LocalDate today = LocalDate.now();
        if(from.getExpirationDate().isBefore(today)) {
            throw new IllegalStateException("The card used for the charge is expired.");
        }
        if(to.getExpirationDate().isBefore(today)) {
            throw new IllegalStateException("The card used for the deposit is expired.");
        }

        if(from.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient funds for the transfer");
        }
    }
}
