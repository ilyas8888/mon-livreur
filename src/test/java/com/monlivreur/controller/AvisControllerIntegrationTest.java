package com.monlivreur.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.monlivreur.dto.request.AvisRequest;
import com.monlivreur.dto.response.AvisResponse;
import com.monlivreur.config.SecurityConfig;
import com.monlivreur.exception.GlobalExceptionHandler;
import com.monlivreur.security.JwtAuthFilter;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.service.AvisService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = AvisController.class, excludeFilters = {
        @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = {SecurityConfig.class, JwtAuthFilter.class})
})
@Import({ControllerTestSecurityConfig.class, GlobalExceptionHandler.class})
class AvisControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AvisService avisService;


    @Test
    void getAvisByLivreurShouldBePublic() throws Exception {
        when(avisService.getAvisByLivreur(8L)).thenReturn(List.of(
                AvisResponse.builder()
                        .id(20L)
                        .clientId(1L)
                        .livreurId(8L)
                        .note(5)
                        .commentaire("Excellent service")
                        .build()
        ));

        mockMvc.perform(get("/api/avis/livreur/8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].note").value(5))
                .andExpect(jsonPath("$[0].commentaire").value("Excellent service"));
    }

    @Test
    void ajouterAvisShouldRequireClientRole() throws Exception {
        User client = authenticatedUser(1L, Role.CLIENT);
        AvisRequest request = validAvisRequest();

        when(avisService.ajouterAvis(eq(1L), any(AvisRequest.class)))
                .thenReturn(AvisResponse.builder()
                        .id(20L)
                        .clientId(1L)
                        .livreurId(8L)
                        .note(5)
                        .commentaire("Excellent service")
                        .build());

        mockMvc.perform(post("/api/avis")
                        .with(authentication(tokenFor(client)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(20L))
                .andExpect(jsonPath("$.note").value(5));
    }

    @Test
    void ajouterAvisShouldReturnBadRequestWhenNoteIsInvalid() throws Exception {
        User client = authenticatedUser(1L, Role.CLIENT);
        AvisRequest request = new AvisRequest();
        request.setLivreurId(8L);
        request.setNote(6);

        mockMvc.perform(post("/api/avis")
                        .with(authentication(tokenFor(client)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.note").exists());
    }

    @Test
    void ajouterAvisShouldRejectLivreurRole() throws Exception {
        User livreur = authenticatedUser(2L, Role.LIVREUR);

        mockMvc.perform(post("/api/avis")
                        .with(authentication(tokenFor(livreur)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validAvisRequest())))
                .andExpect(status().isForbidden());
    }

    private AvisRequest validAvisRequest() {
        AvisRequest request = new AvisRequest();
        request.setLivreurId(8L);
        request.setNote(5);
        request.setCommentaire("Excellent service");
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
