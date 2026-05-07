package com.monlivreur.dto.request;

import com.monlivreur.model.enums.TypeVehicule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class LivreurProfileRequest {

    @NotBlank(message = "La ville est obligatoire")
    private String ville;

    private String adresse;

    @NotNull(message = "Le type de véhicule est obligatoire")
    private TypeVehicule typeVehicule;

    private String description;

    @NotNull(message = "Le tarif est obligatoire")
    @Positive(message = "Le tarif doit être positif")
    private Double tarif;

    private boolean disponible;
}
