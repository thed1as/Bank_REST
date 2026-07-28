package com.example.bankcards.controller;

import com.example.bankcards.config.SecurityConfig;
import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.service.TransferService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransferController.class)
@Import({SecurityConfig.class})
class TransferControllerTest extends AbstractControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TransferService transferService;

    private TransferRequest createRequest() {
        TransferRequest request = new TransferRequest();

         request.setFrom(UUID.randomUUID());
         request.setTo(UUID.randomUUID());
         request.setAmount(BigDecimal.valueOf(500));

        return request;
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("POST /user/transfer")
    void transfer() throws Exception {

        TransferRequest request = createRequest();

        doNothing().when(transferService).transfer(any());

        mockMvc.perform(post("/api/v1/user/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<TransferRequest> captor =
                ArgumentCaptor.forClass(TransferRequest.class);

        verify(transferService).transfer(captor.capture());

         assertEquals(request.getAmount(), captor.getValue().getAmount());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Validation failed")
    void transferValidation() throws Exception {

        TransferRequest request = new TransferRequest();

        mockMvc.perform(post("/api/v1/user/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(transferService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanTransfer() throws Exception {

        TransferRequest request = createRequest();

        doNothing().when(transferService).transfer(any());

        mockMvc.perform(post("/api/v1/user/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(transferService).transfer(any());
    }

    @Test
    @DisplayName("Unauthorized")
    void unauthorized() throws Exception {

        mockMvc.perform(post("/api/v1/user/transfer"))
                .andExpect(status().isForbidden());
    }
}