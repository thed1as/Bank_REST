package com.example.bankcards.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class CardRequest {
    @NotNull
    private UUID userId;
    @NotNull
    @PositiveOrZero
    private BigDecimal balance;
}
