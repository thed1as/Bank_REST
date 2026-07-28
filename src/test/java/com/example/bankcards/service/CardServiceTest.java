package com.example.bankcards.service;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.mapper.CardMapper;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CardMapper cardMapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private CardService cardService;

    private User user;
    private CardRequest request;
    private Card card;
    private CardResponse response;

    @BeforeEach
    void setUp() {

        user = User.builder()
                .id(UUID.randomUUID())
                .build();

        request = new CardRequest();
        request.setUserId(user.getId());
        request.setBalance(BigDecimal.valueOf(5000));

        card = Card.builder()
                .id(UUID.randomUUID())
                .user(user)
                .balance(request.getBalance())
                .status(Status.ACTIVE)
                .cardNumber("1111222233334444")
                .lastFour("4444")
                .expirationDate(LocalDate.now().plusYears(4))
                .build();

        response = CardResponse.builder()
                .id(card.getId())
                .cardNumber("**** **** **** 4444")
                .balance(BigDecimal.valueOf(5000))
                .status(Status.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("should create card successfully")
    void createCard_shouldCreateCardSuccessfully() {

        when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));

        when(cardRepository.save(any(Card.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(cardMapper.toCardResponse(any(Card.class)))
                .thenReturn(response);

        CardResponse result = cardService.createCard(request);

        assertThat(result).isEqualTo(response);

        ArgumentCaptor<Card> captor = ArgumentCaptor.forClass(Card.class);

        verify(cardRepository).save(captor.capture());

        Card savedCard = captor.getValue();

        assertThat(savedCard.getUser()).isEqualTo(user);
        assertThat(savedCard.getBalance()).isEqualByComparingTo(request.getBalance());
        assertThat(savedCard.getStatus()).isEqualTo(Status.ACTIVE);

        assertThat(savedCard.getCardNumber())
                .hasSize(16);

        assertThat(savedCard.getLastFour())
                .isEqualTo(savedCard.getCardNumber().substring(12));

        assertThat(savedCard.getExpirationDate())
                .isAfter(LocalDate.now().plusYears(3));

        verify(cardMapper).toCardResponse(any(Card.class));
    }

    @Test
    @DisplayName("shouldn't create card user not found")
    void createCard_shouldThrowException_whenUserNotFound() {

        when(userRepository.findById(any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.createCard(request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("User not found");

        verify(cardRepository, never()).save(any());
        verify(cardMapper, never()).toCardResponse(any());
    }

    @Test
    @DisplayName("shouldn't create card cause card already exists")
    void createCard_shouldRetryGeneration_whenCardAlreadyExists() {

        when(userRepository.findById(user.getId()))
                .thenReturn(Optional.of(user));

        when(cardRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(cardMapper.toCardResponse(any()))
                .thenReturn(response);

        cardService.createCard(request);

        verify(cardRepository).save(any(Card.class));
    }

    @Test
    @DisplayName("should return page of card")
    void getAll_shouldReturnMappedPage() {

        Pageable pageable = PageRequest.of(0, 10);

        Page<Card> page = new PageImpl<>(List.of(card));

        when(cardRepository.findAll(pageable))
                .thenReturn(page);

        when(cardMapper.toCardResponse(card))
                .thenReturn(response);

        Page<CardResponse> result = cardService.getAll(pageable);

        assertThat(result.getContent())
                .containsExactly(response);

        assertThat(result.getTotalElements())
                .isEqualTo(1);

        verify(cardRepository).findAll(pageable);
        verify(cardMapper).toCardResponse(card);
    }

    @Test
    @DisplayName("should return empty page of card")
    void getAll_shouldReturnEmptyPage() {

        Pageable pageable = PageRequest.of(0, 10);

        when(cardRepository.findAll(pageable))
                .thenReturn(Page.empty());

        Page<CardResponse> result = cardService.getAll(pageable);

        assertThat(result).isEmpty();

        verify(cardRepository).findAll(pageable);
        verify(cardMapper, never()).toCardResponse(any());
    }

    @Test
    @DisplayName("should return card by id")
    void getCardById_shouldReturnCard() {

        UUID id = UUID.randomUUID();

        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);

        card.setUser(user);

        when(userService.getCurrentUserId())
                .thenReturn(userId);

        when(cardRepository.findById(id))
                .thenReturn(Optional.of(card));

        when(cardMapper.toCardResponse(card))
                .thenReturn(response);

        CardResponse result = cardService.getCardById(id);

        assertThat(result).isEqualTo(response);

        verify(cardRepository).findById(id);
        verify(cardMapper).toCardResponse(card);
    }

    @Test
    @DisplayName("should throw exception cause card not found")
    void getCardById_shouldThrowException_whenCardNotFound() {

        UUID id = UUID.randomUUID();

        when(cardRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.getCardById(id))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Card not found");

        verify(cardMapper, never()).toCardResponse(any());
    }

    @Test
    @DisplayName("Successfully blocked")
    void blockCardById_shouldBlockCard() {

        card.setStatus(Status.ACTIVE);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        cardService.blockCardById(card.getId());

        assertThat(card.getStatus()).isEqualTo(Status.BLOCKED);

        verify(cardRepository).findById(card.getId());
    }

    @Test
    @DisplayName("Card not found")
    void blockCardById_shouldThrow_whenCardNotFound() {

        UUID id = UUID.randomUUID();

        when(cardRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.blockCardById(id))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("Card already blocked")
    void blockCardById_shouldThrow_whenAlreadyBlocked() {

        card.setStatus(Status.BLOCKED);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.blockCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card already blocked");
    }

    @DisplayName("expired card should throw IllegalStateException")
    @Test
    void blockCardById_shouldThrow_whenExpired() {

        card.setStatus(Status.ACTIVE);
        card.setExpirationDate(LocalDate.now().minusDays(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.blockCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot block an expired card, it is already inactive");
    }

    @DisplayName("sucessfully blocked card")
    @Test
    void blockUserCardById_shouldBlockOwnCard() {

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        card.setStatus(Status.ACTIVE);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        cardService.blockUserCardById(card.getId());

        assertThat(card.getStatus()).isEqualTo(Status.BLOCKED);
    }

    @DisplayName("Card not found should throw entity not found")
    @Test
    void blockUserCardById_shouldThrow_whenCardNotFound() {

        UUID id = UUID.randomUUID();

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        when(cardRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.blockUserCardById(id))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Card not found: " + id);
    }

    @DisplayName("user tried to block another user cards should throw access denied exception")
    @Test
    void blockUserCardById_shouldThrow_whenCardBelongsToAnotherUser() {

        User another = User.builder()
                .id(UUID.randomUUID())
                .build();

        card.setUser(another);

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.blockUserCardById(card.getId()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("You can't control someone else's card");
    }

    @Test
    @DisplayName("Already blocked card should throw illegal state exceptiobnbn")
    void blockUserCardById_shouldThrow_whenAlreadyBlocked() {

        card.setStatus(Status.BLOCKED);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.blockUserCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card is already blocked");
    }

    @Test
    @DisplayName("expired card should throw illegal state exception")
    void blockUserCardById_shouldThrow_whenExpired() {

        card.setStatus(Status.ACTIVE);
        card.setExpirationDate(LocalDate.now().minusDays(1));

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.blockUserCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot block an expired card, it is already inactive");
    }

    @Test
    @DisplayName("Successfully activated the card")
    void activateCardById_shouldActivateCard() {

        card.setStatus(Status.BLOCKED);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        when(cardRepository.save(any(Card.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(cardMapper.toCardResponse(any(Card.class)))
                .thenReturn(response);

        CardResponse result = cardService.activateCardById(card.getId());

        assertThat(result).isEqualTo(response);
        assertThat(card.getStatus()).isEqualTo(Status.ACTIVE);
    }

    @DisplayName("card not exists should throw not found exception")
    @Test
    void activateCardById_shouldThrow_whenCardNotFound() {

        UUID id = UUID.randomUUID();

        when(cardRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.activateCardById(id))
                .isInstanceOf(EntityNotFoundException.class);
    }
    @DisplayName("card already active should throw IllegalStateException")
    @Test
    void activateCardById_shouldThrow_whenAlreadyActive() {

        card.setStatus(Status.ACTIVE);
        card.setExpirationDate(LocalDate.now().plusYears(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.activateCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card is already active");
    }

    @DisplayName("card is expired should throw illegal state exception")
    @Test
    void activateCardById_shouldThrow_whenExpired() {

        card.setStatus(Status.BLOCKED);
        card.setExpirationDate(LocalDate.now().minusDays(1));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.activateCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot activate an expired card");
    }

    @Test
    @DisplayName("successfully deleted the card")
    void deleteCardById_shouldDeleteCard() {

        card.setBalance(BigDecimal.ZERO);

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        cardService.deleteCardById(card.getId());

        verify(cardRepository).delete(card);
    }

    @Test
    @DisplayName("card not exists should throw entity not found")
    void deleteCardById_shouldThrow_whenCardNotFound() {

        UUID id = UUID.randomUUID();

        when(cardRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.deleteCardById(id))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Card not found: " + id);
    }

    @Test
    @DisplayName("Can't delete with a balance should throw illegal state exception")
    void deleteCardById_shouldThrow_whenBalancePositive() {

        card.setBalance(BigDecimal.valueOf(100));

        when(cardRepository.findById(card.getId()))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.deleteCardById(card.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot delete a card with a positive balance");

        verify(cardRepository, never()).delete(any());
    }

    @DisplayName("Successfully return page of user cards")
    @Test
    void getMy_shouldReturnUserCards() {

        Pageable pageable = PageRequest.of(0, 10);

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        Page<Card> page = new PageImpl<>(List.of(card));

        when(cardRepository.findAllByUser_Id(user.getId(), pageable))
                .thenReturn(page);

        when(cardMapper.toCardResponse(card))
                .thenReturn(response);

        Page<CardResponse> result = cardService.getMy(pageable);

        assertThat(result.getContent())
                .containsExactly(response);

        verify(cardRepository).findAllByUser_Id(user.getId(), pageable);
    }

    @Test
    @DisplayName("return empty page")
    void getMy_shouldReturnEmptyPage() {

        Pageable pageable = PageRequest.of(0, 10);

        when(userService.getCurrentUserId())
                .thenReturn(user.getId());

        when(cardRepository.findAllByUser_Id(user.getId(), pageable))
                .thenReturn(Page.empty());

        Page<CardResponse> result = cardService.getMy(pageable);

        assertThat(result).isEmpty();

        verify(cardMapper, never()).toCardResponse(any());
    }
}