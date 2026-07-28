package com.example.bankcards.service;

import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.repository.CardRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private TransferService transferService;

    private UUID userId;
    private User user;
    private Card fromCard;
    private Card toCard;
    private TransferRequest request;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();

        user = User.builder()
                .id(userId)
                .build();

        fromCard = Card.builder()
                .id(UUID.randomUUID())
                .user(user)
                .status(Status.ACTIVE)
                .balance(BigDecimal.valueOf(1000))
                .expirationDate(LocalDate.now().plusYears(1))
                .build();

        toCard = Card.builder()
                .id(UUID.randomUUID())
                .user(User.builder().id(UUID.randomUUID()).build())
                .status(Status.ACTIVE)
                .balance(BigDecimal.valueOf(300))
                .expirationDate(LocalDate.now().plusYears(1))
                .build();

        request = new TransferRequest();
        request.setFrom(fromCard.getId());
        request.setTo(toCard.getId());
        request.setAmount(BigDecimal.valueOf(200));
    }

    @Test
    void transfer_shouldTransferMoney() {

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        transferService.transfer(request);

        assertThat(fromCard.getBalance()).isEqualByComparingTo("800");
        assertThat(toCard.getBalance()).isEqualByComparingTo("500");
    }

    @Test
    void transfer_shouldThrow_whenSameCard() {

        request.setTo(request.getFrom());

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("It is not possible to transfer to the same card");

        verifyNoInteractions(cardRepository);
    }

    @Test
    void transfer_shouldThrow_whenFromCardNotFound() {

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("from card not found");
    }

    @Test
    void transfer_shouldThrow_whenCardBelongsToAnotherUser() {

        fromCard.setUser(User.builder().id(UUID.randomUUID()).build());

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("The card used for the charge does not belong to you");
    }

    @Test
    void transfer_shouldThrow_whenFromCardBlocked() {

        fromCard.setStatus(Status.BLOCKED);

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The card used for the charge is blocked or inactive.");
    }

    @Test
    void transfer_shouldThrow_whenToCardBlocked() {

        toCard.setStatus(Status.BLOCKED);

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The card used for the deposit is blocked or inactive.");
    }

    @Test
    void transfer_shouldThrow_whenFromCardExpired() {

        fromCard.setExpirationDate(LocalDate.now().minusDays(1));

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The card used for the charge is expired.");
    }

    @Test
    void transfer_shouldThrow_whenToCardExpired() {

        toCard.setExpirationDate(LocalDate.now().minusDays(1));

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("The card used for the deposit is expired.");
    }

    @Test
    void transfer_shouldThrow_whenInsufficientFunds() {

        fromCard.setBalance(BigDecimal.valueOf(100));

        request.setAmount(BigDecimal.valueOf(200));

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(fromCard.getId()))
                .thenReturn(Optional.of(fromCard));

        when(cardRepository.findByIdForUpdate(toCard.getId()))
                .thenReturn(Optional.of(toCard));

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Insufficient funds for the transfer");
    }

    @Test
    void transfer_shouldWork_whenLockOrderIsReversed() {

        UUID bigger = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
        UUID smaller = UUID.fromString("00000000-0000-0000-0000-000000000001");

        fromCard.setId(bigger);
        toCard.setId(smaller);

        request.setFrom(bigger);
        request.setTo(smaller);

        when(userService.getCurrentUserId()).thenReturn(userId);

        when(cardRepository.findByIdForUpdate(smaller))
                .thenReturn(Optional.of(toCard));

        when(cardRepository.findByIdForUpdate(bigger))
                .thenReturn(Optional.of(fromCard));

        transferService.transfer(request);

        assertThat(fromCard.getBalance()).isEqualByComparingTo("800");
        assertThat(toCard.getBalance()).isEqualByComparingTo("500");
    }

}