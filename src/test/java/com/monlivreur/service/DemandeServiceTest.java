package com.monlivreur.service;

import com.monlivreur.dto.request.DemandeRequest;
import com.monlivreur.dto.response.DemandeResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.model.DemandeLivraison;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.repository.DemandeLivraisonRepository;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemandeServiceTest {

    @Mock
    private DemandeLivraisonRepository demandeRepository;

    @Mock
    private LivreurRepository livreurRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private DemandeService demandeService;

    @Test
    void creerDemandeShouldSaveAndNotifyLivreur() {
        User client = User.builder()
                .id(1L)
                .nom("Client")
                .prenom("One")
                .role(Role.CLIENT)
                .build();
        User livreurUser = User.builder()
                .id(2L)
                .nom("Livreur")
                .prenom("Two")
                .build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .ville("Casablanca")
                .disponible(true)
                .typeVehicule(TypeVehicule.MOTO)
                .tarif(35.0)
                .build();

        DemandeRequest request = new DemandeRequest();
        request.setLivreurId(9L);
        request.setAdresseRamassage("Adresse A");
        request.setAdresseLivraison("Adresse B");
        request.setDescription("Petit colis");

        when(userRepository.findById(1L)).thenReturn(Optional.of(client));
        when(livreurRepository.findById(9L)).thenReturn(Optional.of(livreur));
        when(demandeRepository.existsByClientIdAndLivreurIdAndStatutIn(eq(1L), eq(9L), any()))
                .thenReturn(false);
        when(demandeRepository.save(any(DemandeLivraison.class))).thenAnswer(invocation -> {
            DemandeLivraison demande = invocation.getArgument(0);
            demande.setId(100L);
            return demande;
        });

        DemandeResponse response = demandeService.creerDemande(1L, request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getPrix()).isEqualTo(35.0);
        assertThat(response.getStatut()).isEqualTo(StatutDemande.EN_ATTENTE);
        verify(messagingTemplate).convertAndSend("/queue/livreur/9", "Nouvelle demande de livraison reçue !");
    }

    @Test
    void creerDemandeShouldRejectNonClientUser() {
        User livreurUser = User.builder()
                .id(1L)
                .role(Role.LIVREUR)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(livreurUser));

        assertThatThrownBy(() -> demandeService.creerDemande(1L, new DemandeRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Seul un client peut créer une demande de livraison");
    }

    @Test
    void creerDemandeShouldRejectUnavailableLivreur() {
        User client = User.builder().id(1L).role(Role.CLIENT).build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .disponible(false)
                .build();

        DemandeRequest request = new DemandeRequest();
        request.setLivreurId(9L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(client));
        when(livreurRepository.findById(9L)).thenReturn(Optional.of(livreur));

        assertThatThrownBy(() -> demandeService.creerDemande(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ce livreur n'est pas disponible actuellement");
    }

    @Test
    void creerDemandeShouldRejectExistingActiveDemand() {
        User client = User.builder().id(1L).role(Role.CLIENT).build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .disponible(true)
                .build();

        DemandeRequest request = new DemandeRequest();
        request.setLivreurId(9L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(client));
        when(livreurRepository.findById(9L)).thenReturn(Optional.of(livreur));
        when(demandeRepository.existsByClientIdAndLivreurIdAndStatutIn(eq(1L), eq(9L), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> demandeService.creerDemande(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Vous avez déjà une demande active avec ce livreur");
    }

    @Test
    void changerStatutShouldUpdateWhenCalledByLivreur() {
        User client = User.builder()
                .id(1L)
                .nom("Client")
                .prenom("One")
                .build();
        User livreurUser = User.builder()
                .id(2L)
                .nom("Livreur")
                .prenom("Two")
                .build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .adresseRamassage("Adresse A")
                .adresseLivraison("Adresse B")
                .statut(StatutDemande.EN_ATTENTE)
                .prix(30.0)
                .build();

        when(demandeRepository.findById(100L)).thenReturn(Optional.of(demande));
        when(demandeRepository.save(demande)).thenReturn(demande);

        DemandeResponse response = demandeService.changerStatut(100L, 2L, StatutDemande.ACCEPTEE);

        assertThat(response.getStatut()).isEqualTo(StatutDemande.ACCEPTEE);
        verify(messagingTemplate).convertAndSend("/queue/client/1", "Votre demande est maintenant : ACCEPTEE");
        verify(messagingTemplate, never()).convertAndSend("/queue/livreur/9", "Une demande a été annulée par le client.");
    }

    @Test
    void changerStatutShouldNotifyLivreurWhenClientCancels() {
        User client = User.builder().id(1L).build();
        User livreurUser = User.builder().id(2L).build();
        Livreur livreur = Livreur.builder().id(9L).user(livreurUser).build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .statut(StatutDemande.EN_ATTENTE)
                .build();

        when(demandeRepository.findById(100L)).thenReturn(Optional.of(demande));
        when(demandeRepository.save(demande)).thenReturn(demande);

        DemandeResponse response = demandeService.changerStatut(100L, 1L, StatutDemande.ANNULEE);

        assertThat(response.getStatut()).isEqualTo(StatutDemande.ANNULEE);
        verify(messagingTemplate).convertAndSend("/queue/client/1", "Votre demande est maintenant : ANNULEE");
        verify(messagingTemplate).convertAndSend("/queue/livreur/9", "Une demande a été annulée par le client.");
    }

    @Test
    void changerStatutShouldRejectUnauthorizedUser() {
        User client = User.builder().id(1L).build();
        User livreurUser = User.builder().id(2L).build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .build();

        when(demandeRepository.findById(100L)).thenReturn(Optional.of(demande));

        assertThatThrownBy(() -> demandeService.changerStatut(100L, 99L, StatutDemande.ANNULEE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Vous n'êtes pas autorisé à modifier cette demande");
    }

    @Test
    void changerStatutShouldRejectClientTransitionOtherThanAnnulation() {
        User client = User.builder().id(1L).build();
        User livreurUser = User.builder().id(2L).build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .statut(StatutDemande.EN_ATTENTE)
                .build();

        when(demandeRepository.findById(100L)).thenReturn(Optional.of(demande));

        assertThatThrownBy(() -> demandeService.changerStatut(100L, 1L, StatutDemande.ACCEPTEE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Le client ne peut annuler qu'une demande");
    }

    @Test
    void changerStatutShouldRejectInvalidLivreurTransition() {
        User client = User.builder().id(1L).build();
        User livreurUser = User.builder().id(2L).build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .statut(StatutDemande.EN_ATTENTE)
                .build();

        when(demandeRepository.findById(100L)).thenReturn(Optional.of(demande));

        assertThatThrownBy(() -> demandeService.changerStatut(100L, 2L, StatutDemande.LIVREE))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Transition de statut non autorisée");
    }

    @Test
    void getMesDemandesLivreurShouldResolveLivreurByUserId() {
        User client = User.builder()
                .id(1L)
                .nom("Client")
                .prenom("One")
                .build();
        User livreurUser = User.builder()
                .id(2L)
                .nom("Livreur")
                .prenom("Two")
                .build();
        Livreur livreur = Livreur.builder()
                .id(9L)
                .user(livreurUser)
                .build();
        DemandeLivraison demande = DemandeLivraison.builder()
                .id(100L)
                .client(client)
                .livreur(livreur)
                .adresseRamassage("Adresse A")
                .adresseLivraison("Adresse B")
                .statut(StatutDemande.ACCEPTEE)
                .prix(30.0)
                .build();

        when(livreurRepository.findByUserId(2L)).thenReturn(Optional.of(livreur));
        when(demandeRepository.findByLivreurIdOrderByCreatedAtDesc(9L)).thenReturn(List.of(demande));

        List<DemandeResponse> responses = demandeService.getMesDemandesLivreur(2L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getLivreurId()).isEqualTo(9L);
    }
}
