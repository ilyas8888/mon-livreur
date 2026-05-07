package com.monlivreur.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.monlivreur.config.SecurityConfig;
import com.monlivreur.dto.request.LivreurProfileRequest;
import com.monlivreur.dto.response.LivreurResponse;
import com.monlivreur.dto.response.SuggestionLivreurResponse;
import com.monlivreur.exception.GlobalExceptionHandler;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.security.JwtAuthFilter;
import com.monlivreur.service.LivreurService;
import com.monlivreur.service.SuggestionLivreurService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = LivreurController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {SecurityConfig.class, JwtAuthFilter.class})
})
@Import({ControllerTestSecurityConfig.class, GlobalExceptionHandler.class})
class LivreurControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LivreurService livreurService;

    @MockBean
    private SuggestionLivreurService suggestionLivreurService;

    @Test
    void searchShouldBePublicAndReturnResults() throws Exception {
        LivreurResponse livreur = LivreurResponse.builder()
                .id(5L)
                .nom("Karim")
                .prenom("Ali")
                .ville("Casablanca")
                .disponible(true)
                .typeVehicule(TypeVehicule.MOTO)
                .tarif(25.0)
                .noteMoyenne(4.8)
                .nombreAvis(14)
                .build();

        when(livreurService.search("Casablanca", TypeVehicule.MOTO))
                .thenReturn(List.of(livreur));

        mockMvc.perform(get("/api/livreurs/search")
                        .param("ville", "Casablanca")
                        .param("typeVehicule", "MOTO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Karim"))
                .andExpect(jsonPath("$[0].ville").value("Casablanca"))
                .andExpect(jsonPath("$[0].typeVehicule").value("MOTO"));
    }

    @Test
    void saveProfileShouldRejectAnonymousUser() throws Exception {
        LivreurProfileRequest request = validProfileRequest();

        mockMvc.perform(post("/api/livreurs/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void saveProfileShouldAcceptLivreurRole() throws Exception {
        User livreurUser = authenticatedUser(9L, Role.LIVREUR);
        LivreurProfileRequest request = validProfileRequest();

        when(livreurService.createOrUpdateProfile(eq(9L), any(LivreurProfileRequest.class)))
                .thenReturn(LivreurResponse.builder()
                        .id(4L)
                        .userId(9L)
                        .ville("Casablanca")
                        .disponible(true)
                        .typeVehicule(TypeVehicule.MOTO)
                        .tarif(25.0)
                        .build());

        mockMvc.perform(post("/api/livreurs/profile")
                        .with(authentication(tokenFor(livreurUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(9L))
                .andExpect(jsonPath("$.typeVehicule").value("MOTO"));
    }

    @Test
    void saveProfileShouldRejectClientRole() throws Exception {
        User clientUser = authenticatedUser(3L, Role.CLIENT);

        mockMvc.perform(post("/api/livreurs/profile")
                        .with(authentication(tokenFor(clientUser)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validProfileRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void suggestShouldReturnRecommendationWithoutAuthentication() throws Exception {
        SuggestionLivreurResponse response = SuggestionLivreurResponse.builder()
                .livreur(LivreurResponse.builder()
                        .id(5L)
                        .nom("Karim")
                        .prenom("Ali")
                        .ville("Casablanca")
                        .build())
                .explication("Meilleure note avec un tarif raisonnable.")
                .source("CLAUDE")
                .build();

        when(suggestionLivreurService.suggererMeilleurLivreur("Casablanca")).thenReturn(response);

        mockMvc.perform(get("/api/livreurs/suggestion").param("ville", "Casablanca"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("CLAUDE"))
                .andExpect(jsonPath("$.livreur.id").value(5L));
    }

    @Test
    void toggleDisponibiliteShouldRequireLivreurRole() throws Exception {
        User livreurUser = authenticatedUser(9L, Role.LIVREUR);

        when(livreurService.toggleDisponibilite(9L))
                .thenReturn(LivreurResponse.builder()
                        .id(4L)
                        .userId(9L)
                        .disponible(false)
                        .build());

        mockMvc.perform(patch("/api/livreurs/disponibilite")
                        .with(authentication(tokenFor(livreurUser))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponible").value(false));
    }

    private LivreurProfileRequest validProfileRequest() {
        LivreurProfileRequest request = new LivreurProfileRequest();
        request.setVille("Casablanca");
        request.setAdresse("Maarif");
        request.setTypeVehicule(TypeVehicule.MOTO);
        request.setDescription("Livraison rapide");
        request.setTarif(25.0);
        request.setDisponible(true);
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
