package com.monlivreur.controller;

import com.monlivreur.dto.request.LivreurProfileRequest;
import com.monlivreur.dto.response.LivreurResponse;
import com.monlivreur.dto.response.SuggestionLivreurResponse;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.service.LivreurService;
import com.monlivreur.service.SuggestionLivreurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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

@RestController
@RequestMapping("/api/livreurs")
@RequiredArgsConstructor
@Tag(name = "Livreurs")
public class LivreurController {

    private final LivreurService livreurService;
    private final SuggestionLivreurService suggestionLivreurService;

    @PostMapping("/profile")
    @PreAuthorize("hasRole('LIVREUR')")
    @Operation(summary = "Créer ou mettre à jour le profil livreur")
    public ResponseEntity<LivreurResponse> saveProfile(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody LivreurProfileRequest request) {
        return ResponseEntity.ok(livreurService.createOrUpdateProfile(user.getId(), request));
    }

    @PatchMapping("/disponibilite")
    @PreAuthorize("hasRole('LIVREUR')")
    @Operation(summary = "Basculer la disponibilité (disponible / indisponible)")
    public ResponseEntity<LivreurResponse> toggleDisponibilite(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(livreurService.toggleDisponibilite(user.getId()));
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher les livreurs disponibles, filtrables par ville")
    public ResponseEntity<java.util.List<LivreurResponse>> search(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) TypeVehicule typeVehicule) {
        return ResponseEntity.ok(livreurService.search(ville, typeVehicule));
    }

    @GetMapping("/suggestion")
    @Operation(summary = "Suggérer le meilleur livreur disponible selon la ville, la note et le tarif")
    public ResponseEntity<SuggestionLivreurResponse> suggest(@RequestParam String ville) {
        return ResponseEntity.ok(suggestionLivreurService.suggererMeilleurLivreur(ville));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Voir le profil d'un livreur")
    public ResponseEntity<LivreurResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(livreurService.getLivreurById(id));
    }
}
