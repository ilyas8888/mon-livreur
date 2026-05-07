package com.monlivreur.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DemandeRequest {

    @NotNull(message = "L'identifiant du livreur est obligatoire")
    private Long livreurId;

    @NotBlank(message = "L'adresse de ramassage est obligatoire")
    private String adresseRamassage;

    @NotBlank(message = "L'adresse de livraison est obligatoire")
    private String adresseLivraison;

    private String description;
}
