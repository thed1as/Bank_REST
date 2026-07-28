package com.example.bankcards.controller;


import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
public class UserCardController {
    private final CardService cardService;

    @GetMapping("/user/cards")
    public ResponseEntity<Page<CardResponse>> getMyCards(
            @PageableDefault(size = 5) Pageable pageable) {
        Page<CardResponse> resp = cardService.getMy(pageable);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @GetMapping("/user/cards/{id}")
    public ResponseEntity<CardResponse> getCardById(@PathVariable UUID id) {
        CardResponse resp = cardService.getCardById(id);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/user/cards/{id}/block")
    public ResponseEntity<Void> blockMyCard(@PathVariable UUID id) {
        cardService.blockUserCardById(id);
        return ResponseEntity.status(HttpStatus.OK).build();
    }
}
