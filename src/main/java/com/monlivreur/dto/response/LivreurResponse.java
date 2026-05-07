package com.monlivreur.dto.response;

import com.monlivreur.model.enums.TypeVehicule;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LivreurResponse {
    private Long id;
    private Long userId;
    private String nom;
    private String prenom;
    private String telephone;
    private String ville;
    private String adresse;
    private boolean disponible;
    private TypeVehicule typeVehicule;
    private String description;
    private Double tarif;
    private Double noteMoyenne;
    private Integer nombreAvis;
}
