package com.example.bankcards.controller;

import com.example.bankcards.config.SecurityConfig;
import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.repository.UserRepository;
import com.example.bankcards.security.JwtFilter;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminCardController.class)
@Import({SecurityConfig.class})
@AutoConfigureMockMvc(addFilters = false)
class AdminCardControllerTest extends AbstractControllerTest{

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CardService cardService;

    private CardRequest createRequest() {
        CardRequest request = new CardRequest();
        request.setUserId(UUID.randomUUID());
        request.setBalance(BigDecimal.valueOf(1000));
        return request;
    }

    private CardResponse createResponse(UUID id) {
        return CardResponse.builder()
                .id(id)
                .cardNumber("1234567812345678")
                .ownerName("John Doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(Status.ACTIVE)
                .balance(BigDecimal.valueOf(1000))
                .build();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST /admin/cards")
    void createCard() throws Exception {

        CardRequest request = createRequest();
        UUID id = UUID.randomUUID();

        CardResponse response = createResponse(id);

        when(cardService.createCard(any(CardRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/admin/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andDo(print())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.ownerName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000));

        verify(cardService).createCard(any(CardRequest.class));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("POST validation")
    void createCardValidation() throws Exception {

        CardRequest request = new CardRequest();

        mockMvc.perform(post("/api/v1/admin/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cardService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET all cards")
    void getAllCards() throws Exception {

        UUID id = UUID.randomUUID();

        CardResponse response = createResponse(id);

        Page<CardResponse> page = new PageImpl<>(
                List.of(response),
                PageRequest.of(0, 5),
                1
        );

        when(cardService.getAll(any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/admin/cards"))
                .andExpect(status().isOk())

                // Page
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.number").value(0))

                // Content
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.content[0].ownerName").value("John Doe"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].balance").value(1000));

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(cardService).getAll(captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET card by id")
    void getCardById() throws Exception {

        UUID id = UUID.randomUUID();

        CardResponse response = createResponse(id);

        when(cardService.getCardById(id))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/admin/cards/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.ownerName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000));

        verify(cardService).getCardById(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PATCH block card")
    void blockCard() throws Exception {

        UUID id = UUID.randomUUID();

        doNothing().when(cardService).blockCardById(id);

        mockMvc.perform(
                        patch("/api/v1/admin/cards/{id}/block", id))
                .andExpect(status().isOk());

        verify(cardService).blockCardById(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("PATCH activate card")
    void activateCard() throws Exception {

        UUID id = UUID.randomUUID();

        CardResponse response = createResponse(id);

        when(cardService.activateCardById(id))
                .thenReturn(response);

        mockMvc.perform(
                        patch("/api/v1/admin/cards/{id}/activate", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.ownerName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000));

        verify(cardService).activateCardById(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("DELETE card")
    void deleteCard() throws Exception {

        UUID id = UUID.randomUUID();

        doNothing().when(cardService).deleteCardById(id);

        mockMvc.perform(delete("/api/v1/admin/cards/{id}", id))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCardById(id);
    }
}