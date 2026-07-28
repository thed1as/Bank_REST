package com.example.bankcards.dto.response;

import com.example.bankcards.entity.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CardResponse {
    private UUID id;
    private String cardNumber;
    private String ownerName;
    private LocalDate expirationDate;
    private Status status;
    private BigDecimal balance;
}
