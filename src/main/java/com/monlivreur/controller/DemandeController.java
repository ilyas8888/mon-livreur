package com.monlivreur.controller;

import com.monlivreur.dto.request.DemandeRequest;
import com.monlivreur.dto.response.DemandeResponse;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.service.DemandeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demandes")
@RequiredArgsConstructor
@Tag(name = "Demandes de livraison")
public class DemandeController {

    private final DemandeService demandeService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Créer une demande de livraison")
    public ResponseEntity<DemandeResponse> creer(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody DemandeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(demandeService.creerDemande(user.getId(), request));
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'une demande (ACCEPTEE, REFUSEE, EN_COURS, LIVREE, ANNULEE)")
    public ResponseEntity<DemandeResponse> changerStatut(
            @PathVariable Long id,
            @RequestParam StatutDemande statut,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(demandeService.changerStatut(id, user.getId(), statut));
    }

    @GetMapping("/mes-demandes")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Historique des demandes du client connecté")
    public ResponseEntity<List<DemandeResponse>> mesDemandes(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(demandeService.getMesDemandesClient(user.getId()));
    }

    @GetMapping("/mes-livraisons")
    @PreAuthorize("hasRole('LIVREUR')")
    @Operation(summary = "Historique des livraisons du livreur connecté")
    public ResponseEntity<List<DemandeResponse>> mesLivraisons(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(demandeService.getMesDemandesLivreur(user.getId()));
    }
}
