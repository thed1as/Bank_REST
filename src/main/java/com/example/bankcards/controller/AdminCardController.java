package com.example.bankcards.controller;

import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.service.CardService;
import jakarta.validation.Valid;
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
@PreAuthorize("hasRole('ADMIN')")
public class AdminCardController {
    private final CardService cardService;

    @PostMapping("/admin/cards")
    public ResponseEntity<CardResponse> create (
            @Valid @RequestBody CardRequest req
    ) {
        CardResponse resp = cardService.createCard(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(resp);
    }

    @GetMapping("/admin/cards")
    public ResponseEntity<Page<CardResponse>> getAllCard(
            @PageableDefault(size = 5) Pageable pageable) {
        Page<CardResponse> resp = cardService.getAll(pageable);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @GetMapping("/admin/cards/{id}")
    public ResponseEntity<CardResponse> getCardById(@PathVariable UUID id) {
        CardResponse resp = cardService.getCardById(id);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PatchMapping("/admin/cards/{id}/block")
    public ResponseEntity<Void> blockCard(@PathVariable UUID id) {
        cardService.blockCardById(id);
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PatchMapping("/admin/cards/{id}/activate")
    public ResponseEntity<CardResponse> activateCard(@PathVariable UUID id) {
        CardResponse resp = cardService.activateCardById(id);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @DeleteMapping("/admin/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCardById(@PathVariable UUID id) {
        cardService.deleteCardById(id);
    }
}
