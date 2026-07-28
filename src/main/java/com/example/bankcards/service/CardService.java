package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.mapper.CardMapper;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.util.CardNumberGenerator;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CardService {
    private final UserRepository userRepository;
    private final CardMapper cardMapper;
    private final CardRepository cardRepository;
    private final UserService userService;

    @Transactional
    public CardResponse createCard(@Valid CardRequest req) {
        User user = userRepository.findById(req.getUserId()).orElseThrow(() -> new EntityNotFoundException("User not found"));

        String fullCardNumber = CardNumberGenerator.generateCardNumber();
        String lastFour = fullCardNumber.substring(fullCardNumber.length() - 4);

        Card card = Card.builder()
                .lastFour(lastFour)
                .user(user)
                .expirationDate(LocalDate.from(LocalDateTime.now().plusYears(4)))
                .status(Status.ACTIVE)
                .balance(req.getBalance())
                .cardNumber(fullCardNumber)
                .build();

        return cardMapper.toCardResponse(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getAll(Pageable pageable) {
        return cardRepository.findAll(pageable).map(cardMapper::toCardResponse);
    }

    @Transactional(readOnly = true)
    public CardResponse getCardById(UUID id) {
        UUID userId = userService.getCurrentUserId();

        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Card not found"));
        if(!card.getUser().getId().equals(userId) && !userService.isCurrentUserAdmin()) {
            throw new AccessDeniedException("That isn't your card");
        }
        return cardMapper.toCardResponse(card);
    }

    @Transactional
    public void blockCardById(UUID id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(EntityNotFoundException::new);

        if(card.getStatus().equals(Status.BLOCKED)) {
            throw new IllegalStateException("Card already blocked");
        }
        if(card.getExpirationDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot block an expired card, it is already inactive");
        }

        card.setStatus(Status.BLOCKED);
    }

    @Transactional
    public void blockUserCardById(UUID id) {
        UUID userId = userService.getCurrentUserId();
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Card not found: " + id));

        if(!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can't control someone else's card");
        }
        if(card.getStatus().equals(Status.BLOCKED)) {
            throw new IllegalStateException("Card is already blocked");
        }
        if(card.getExpirationDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot block an expired card, it is already inactive");
        }

        card.setStatus(Status.BLOCKED);
    }

    @Transactional
    public CardResponse activateCardById(UUID id) {
        Card card = cardRepository.findById(id).orElseThrow(EntityNotFoundException::new);

        if (card.getStatus() == Status.ACTIVE) {
            throw new IllegalStateException("Card is already active");
        }
        if (card.getExpirationDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot activate an expired card");
        }

        card.setStatus(Status.ACTIVE);
        return cardMapper.toCardResponse(cardRepository.save(card));
    }

    @Transactional
    public void deleteCardById(UUID id) {
        Card card = cardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Card not found: " + id));
        if(card.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("Cannot delete a card with a positive balance");
        }

        cardRepository.delete(card);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getMy(Pageable pageable) {
        UUID userId = userService.getCurrentUserId();
        return cardRepository.findAllByUser_Id(userId, pageable).map(cardMapper::toCardResponse);
    }
}
