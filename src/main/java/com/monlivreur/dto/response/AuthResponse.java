package com.monlivreur.dto.response;

import com.monlivreur.model.enums.Role;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AuthResponse {
    private String token;
    private String type;
    private Long userId;
    private String nom;
    private String prenom;
    private String email;
    private Role role;
}
