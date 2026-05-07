package com.monlivreur.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SuggestionLivreurResponse {
    private LivreurResponse livreur;
    private String explication;
    private String source;
}
