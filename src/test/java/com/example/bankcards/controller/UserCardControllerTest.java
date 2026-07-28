package com.example.bankcards.controller;

import com.example.bankcards.config.SecurityConfig;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.enums.Status;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserCardController.class)
@Import({SecurityConfig.class})
class UserCardControllerTest extends AbstractControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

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
    @WithMockUser(roles = "USER")
    @DisplayName("GET /user/cards")
    void getMyCards() throws Exception {

        UUID id = UUID.randomUUID();

        Page<CardResponse> page = new PageImpl<>(
                List.of(createResponse(id)),
                PageRequest.of(0, 5),
                1
        );

        when(cardService.getMy(any(Pageable.class)))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/user/cards"))
                .andExpect(status().isOk())

                // page
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))

                // content
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.content[0].cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.content[0].ownerName").value("John Doe"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].balance").value(1000));

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(cardService).getMy(captor.capture());

        Pageable pageable = captor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("GET /user/cards/{id}")
    void getCardById() throws Exception {

        UUID id = UUID.randomUUID();

        when(cardService.getCardById(id))
                .thenReturn(createResponse(id));

        mockMvc.perform(get("/api/v1/user/cards/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.cardNumber").value("1234567812345678"))
                .andExpect(jsonPath("$.ownerName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000));

        verify(cardService).getCardById(id);
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("POST /user/cards/{id}/block")
    void blockMyCard() throws Exception {

        UUID id = UUID.randomUUID();

        doNothing().when(cardService).blockUserCardById(id);

        mockMvc.perform(post("/api/v1/user/cards/{id}/block", id))
                .andExpect(status().isOk());

        verify(cardService).blockUserCardById(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Admin can access user endpoints")
    void adminCanAccess() throws Exception {

        when(cardService.getCardById(any()))
                .thenReturn(createResponse(UUID.randomUUID()));

        mockMvc.perform(get("/api/v1/user/cards/{id}", UUID.randomUUID()))
                .andExpect(status().isOk());

        verify(cardService).getCardById(any());
    }

    @Test
    @DisplayName("Unauthorized")
    void unauthorized() throws Exception {

        mockMvc.perform(get("/api/v1/user/cards"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(cardService);
    }
}