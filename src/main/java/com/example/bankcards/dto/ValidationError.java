package com.example.bankcards.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class ValidationError {
    private Map<String, String > errors;
}
