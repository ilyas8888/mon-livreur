package com.monlivreur.service;

import com.monlivreur.dto.request.AvisRequest;
import com.monlivreur.dto.response.AvisResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.model.Avis;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.repository.AvisRepository;
import com.monlivreur.repository.DemandeLivraisonRepository;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvisServiceTest {

    @Mock
    private AvisRepository avisRepository;

    @Mock
    private LivreurRepository livreurRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DemandeLivraisonRepository demandeRepository;

    @InjectMocks
    private AvisService avisService;

    @Test
    void ajouterAvisShouldSaveAndRecalculateLivreurRating() {
        User client = User.builder()
                .id(1L)
                .nom("Client")
                .prenom("One")
                .role(Role.CLIENT)
                .build();
        Livreur livreur = Livreur.builder()
                .id(8L)
                .noteMoyenne(0.0)
                .nombreAvis(0)
                .build();

        AvisRequest request = new AvisRequest();
        request.setLivreurId(8L);
        request.setNote(5);
        request.setCommentaire("Très bon service");

        when(userRepository.findById(1L)).thenReturn(Optional.of(client));
        when(livreurRepository.findById(8L)).thenReturn(Optional.of(livreur));
        when(avisRepository.existsByClientIdAndLivreurId(1L, 8L)).thenReturn(false);
        when(demandeRepository.existsByClientIdAndLivreurIdAndStatut(1L, 8L, StatutDemande.LIVREE))
                .thenReturn(true);
        when(avisRepository.save(any(Avis.class))).thenAnswer(invocation -> {
            Avis avis = invocation.getArgument(0);
            avis.setId(20L);
            return avis;
        });
        when(avisRepository.findAverageNoteByLivreurId(8L)).thenReturn(Optional.of(4.666));
        when(avisRepository.countByLivreurId(8L)).thenReturn(3L);
        when(livreurRepository.save(livreur)).thenReturn(livreur);

        AvisResponse response = avisService.ajouterAvis(1L, request);

        assertThat(response.getId()).isEqualTo(20L);
        assertThat(response.getNote()).isEqualTo(5);
        assertThat(livreur.getNoteMoyenne()).isEqualTo(4.7);
        assertThat(livreur.getNombreAvis()).isEqualTo(3);
        verify(livreurRepository).save(livreur);
    }

    @Test
    void ajouterAvisShouldRejectNonClientUser() {
        User livreurUser = User.builder()
                .id(1L)
                .role(Role.LIVREUR)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(livreurUser));

        assertThatThrownBy(() -> avisService.ajouterAvis(1L, new AvisRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Seul un client peut laisser un avis");
    }

    @Test
    void ajouterAvisShouldRejectAlreadyRatedLivreur() {
        User client = User.builder().id(1L).role(Role.CLIENT).build();
        Livreur livreur = Livreur.builder().id(8L).build();
        AvisRequest request = new AvisRequest();
        request.setLivreurId(8L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(client));
        when(livreurRepository.findById(8L)).thenReturn(Optional.of(livreur));
        when(avisRepository.existsByClientIdAndLivreurId(1L, 8L)).thenReturn(true);

        assertThatThrownBy(() -> avisService.ajouterAvis(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Vous avez déjà noté ce livreur");
    }

    @Test
    void getAvisByLivreurShouldReturnMappedResponses() {
        User client = User.builder()
                .id(1L)
                .nom("Client")
                .prenom("One")
                .build();
        Livreur livreur = Livreur.builder().id(8L).build();
        Avis avis = Avis.builder()
                .id(30L)
                .client(client)
                .livreur(livreur)
                .note(4)
                .commentaire("Service correct")
                .build();

        when(livreurRepository.existsById(8L)).thenReturn(true);
        when(avisRepository.findByLivreurIdOrderByCreatedAtDesc(8L)).thenReturn(List.of(avis));

        List<AvisResponse> responses = avisService.getAvisByLivreur(8L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getCommentaire()).isEqualTo("Service correct");
    }
}
