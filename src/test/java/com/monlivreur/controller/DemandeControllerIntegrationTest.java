package com.monlivreur.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.monlivreur.config.SecurityConfig;
import com.monlivreur.dto.request.DemandeRequest;
import com.monlivreur.dto.response.DemandeResponse;
import com.monlivreur.exception.GlobalExceptionHandler;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.security.JwtAuthFilter;
import com.monlivreur.service.DemandeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = DemandeController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {SecurityConfig.class, JwtAuthFilter.class})
})
@Import({ControllerTestSecurityConfig.class, GlobalExceptionHandler.class})
class DemandeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DemandeService demandeService;

    @Test
    void creerShouldReturnCreatedForAuthenticatedClient() throws Exception {
        User client = authenticatedUser(1L, Role.CLIENT);
        DemandeRequest request = validDemandeRequest();

        when(demandeService.creerDemande(eq(1L), any(DemandeRequest.class)))
                .thenReturn(DemandeResponse.builder()
                        .id(100L)
                        .clientId(1L)
                        .livreurId(9L)
                        .statut(StatutDemande.EN_ATTENTE)
                        .prix(35.0)
                        .build());

        mockMvc.perform(post("/api/demandes")
                        .with(authentication(tokenFor(client)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(100L))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
    }

    @Test
    void creerShouldRejectLivreurRole() throws Exception {
        User livreur = authenticatedUser(2L, Role.LIVREUR);

        mockMvc.perform(post("/api/demandes")
                        .with(authentication(tokenFor(livreur)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDemandeRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void creerShouldReturnBadRequestWhenPayloadIsInvalid() throws Exception {
        User client = authenticatedUser(1L, Role.CLIENT);
        DemandeRequest request = new DemandeRequest();

        mockMvc.perform(post("/api/demandes")
                        .with(authentication(tokenFor(client)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.livreurId").exists())
                .andExpect(jsonPath("$.errors.adresseRamassage").exists())
                .andExpect(jsonPath("$.errors.adresseLivraison").exists());
    }

    @Test
    void changerStatutShouldRequireAuthentication() throws Exception {
        mockMvc.perform(patch("/api/demandes/10/statut").param("statut", "ACCEPTEE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void changerStatutShouldAllowAuthenticatedUser() throws Exception {
        User livreur = authenticatedUser(2L, Role.LIVREUR);

        when(demandeService.changerStatut(10L, 2L, StatutDemande.ACCEPTEE))
                .thenReturn(DemandeResponse.builder()
                        .id(10L)
                        .clientId(1L)
                        .livreurId(9L)
                        .statut(StatutDemande.ACCEPTEE)
                        .build());

        mockMvc.perform(patch("/api/demandes/10/statut")
                        .with(authentication(tokenFor(livreur)))
                        .param("statut", "ACCEPTEE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTEE"));
    }

    private DemandeRequest validDemandeRequest() {
        DemandeRequest request = new DemandeRequest();
        request.setLivreurId(9L);
        request.setAdresseRamassage("Adresse A");
        request.setAdresseLivraison("Adresse B");
        request.setDescription("Petit colis");
        return request;
    }

    private User authenticatedUser(Long id, Role role) {
        return User.builder()
                .id(id)
                .nom("Test")
                .prenom("User")
                .email("test@example.com")
                .password("secret")
                .role(role)
                .build();
    }

    private UsernamePasswordAuthenticationToken tokenFor(User user) {
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}
