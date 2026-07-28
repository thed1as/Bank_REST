package com.example.bankcards.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class TransferRequest {
    @NotNull
    @Positive
    private BigDecimal amount;

    @NotNull
    private UUID from;

    @NotNull
    private UUID to;
}
