package com.monlivreur.dto.response;

import com.monlivreur.model.enums.StatutDemande;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DemandeResponse {
    private Long id;
    private Long clientId;
    private String clientNom;
    private String clientPrenom;
    private Long livreurId;
    private String livreurNom;
    private String livreurPrenom;
    private String adresseRamassage;
    private String adresseLivraison;
    private String description;
    private StatutDemande statut;
    private Double prix;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
