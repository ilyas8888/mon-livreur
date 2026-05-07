package com.monlivreur.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AvisResponse {
    private Long id;
    private Long clientId;
    private String clientNom;
    private String clientPrenom;
    private Long livreurId;
    private Integer note;
    private String commentaire;
    private LocalDateTime createdAt;
}
