package com.monlivreur.controller;

import com.monlivreur.dto.request.AvisRequest;
import com.monlivreur.dto.response.AvisResponse;
import com.monlivreur.model.User;
import com.monlivreur.service.AvisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/avis")
@RequiredArgsConstructor
@Tag(name = "Avis")
public class AvisController {

    private final AvisService avisService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Laisser un avis sur un livreur (après livraison complète)")
    public ResponseEntity<AvisResponse> ajouterAvis(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody AvisRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(avisService.ajouterAvis(user.getId(), request));
    }

    @GetMapping("/livreur/{livreurId}")
    @Operation(summary = "Voir tous les avis d'un livreur")
    public ResponseEntity<List<AvisResponse>> getAvisByLivreur(@PathVariable Long livreurId) {
        return ResponseEntity.ok(avisService.getAvisByLivreur(livreurId));
    }
}
