package com.monlivreur.service;

import com.monlivreur.dto.request.DemandeRequest;
import com.monlivreur.dto.response.DemandeResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.exception.ResourceNotFoundException;
import com.monlivreur.model.DemandeLivraison;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.repository.DemandeLivraisonRepository;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DemandeService {

    private static final List<StatutDemande> STATUTS_ACTIFS = List.of(
            StatutDemande.EN_ATTENTE,
            StatutDemande.ACCEPTEE,
            StatutDemande.EN_COURS
    );

    private final DemandeLivraisonRepository demandeRepository;
    private final LivreurRepository livreurRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public DemandeResponse creerDemande(Long clientId, DemandeRequest request) {
        User client = userRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client non trouvé"));

        if (client.getRole() != Role.CLIENT) {
            throw new BusinessException("Seul un client peut créer une demande de livraison");
        }

        Livreur livreur = livreurRepository.findById(request.getLivreurId())
                .orElseThrow(() -> new ResourceNotFoundException("Livreur non trouvé"));

        if (!livreur.isDisponible()) {
            throw new BusinessException("Ce livreur n'est pas disponible actuellement");
        }

        boolean dejaEnCours = demandeRepository.existsByClientIdAndLivreurIdAndStatutIn(
                clientId, livreur.getId(), STATUTS_ACTIFS);
        if (dejaEnCours) {
            throw new BusinessException("Vous avez déjà une demande active avec ce livreur");
        }

        DemandeLivraison demande = DemandeLivraison.builder()
                .client(client)
                .livreur(livreur)
                .adresseRamassage(request.getAdresseRamassage())
                .adresseLivraison(request.getAdresseLivraison())
                .description(request.getDescription())
                .prix(livreur.getTarif())
                .build();

        DemandeLivraison saved = demandeRepository.save(demande);

        messagingTemplate.convertAndSend(
                "/queue/livreur/" + livreur.getId(),
                "Nouvelle demande de livraison reçue !");

        return toResponse(saved);
    }

    @Transactional
    public DemandeResponse changerStatut(Long demandeId, Long userId, StatutDemande nouveauStatut) {
        DemandeLivraison demande = demandeRepository.findById(demandeId)
                .orElseThrow(() -> new ResourceNotFoundException("Demande non trouvée"));

        boolean estLivreur = demande.getLivreur().getUser().getId().equals(userId);
        boolean estClient = demande.getClient().getId().equals(userId);

        if (!estLivreur && !estClient) {
            throw new BusinessException("Vous n'êtes pas autorisé à modifier cette demande");
        }

        validerTransitionStatut(demande.getStatut(), nouveauStatut, estClient, estLivreur);

        demande.setStatut(nouveauStatut);
        DemandeLivraison saved = demandeRepository.save(demande);

        messagingTemplate.convertAndSend(
                "/queue/client/" + demande.getClient().getId(),
                "Votre demande est maintenant : " + nouveauStatut);

        if (nouveauStatut == StatutDemande.ANNULEE) {
            messagingTemplate.convertAndSend(
                    "/queue/livreur/" + demande.getLivreur().getId(),
                    "Une demande a été annulée par le client.");
        }

        return toResponse(saved);
    }

    public List<DemandeResponse> getMesDemandesClient(Long clientId) {
        return demandeRepository.findByClientIdOrderByCreatedAtDesc(clientId)
                .stream().map(this::toResponse).toList();
    }

    public List<DemandeResponse> getMesDemandesLivreur(Long userId) {
        Livreur livreur = livreurRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil livreur non trouvé"));

        return demandeRepository.findByLivreurIdOrderByCreatedAtDesc(livreur.getId())
                .stream().map(this::toResponse).toList();
    }

    private void validerTransitionStatut(StatutDemande statutActuel, StatutDemande nouveauStatut,
                                         boolean estClient, boolean estLivreur) {
        if (statutActuel == nouveauStatut) {
            throw new BusinessException("La demande est déjà au statut : " + nouveauStatut);
        }

        if (estClient) {
            if (nouveauStatut != StatutDemande.ANNULEE) {
                throw new BusinessException("Le client ne peut annuler qu'une demande");
            }

            if (statutActuel != StatutDemande.EN_ATTENTE && statutActuel != StatutDemande.ACCEPTEE) {
                throw new BusinessException("Le client ne peut annuler qu'une demande en attente ou acceptée");
            }
            return;
        }

        if (estLivreur) {
            boolean transitionValide =
                    (statutActuel == StatutDemande.EN_ATTENTE
                            && (nouveauStatut == StatutDemande.ACCEPTEE || nouveauStatut == StatutDemande.REFUSEE))
                    || (statutActuel == StatutDemande.ACCEPTEE && nouveauStatut == StatutDemande.EN_COURS)
                    || (statutActuel == StatutDemande.EN_COURS && nouveauStatut == StatutDemande.LIVREE);

            if (!transitionValide) {
                throw new BusinessException("Transition de statut non autorisée");
            }
        }
    }

    private DemandeResponse toResponse(DemandeLivraison d) {
        return DemandeResponse.builder()
                .id(d.getId())
                .clientId(d.getClient().getId())
                .clientNom(d.getClient().getNom())
                .clientPrenom(d.getClient().getPrenom())
                .livreurId(d.getLivreur().getId())
                .livreurNom(d.getLivreur().getUser().getNom())
                .livreurPrenom(d.getLivreur().getUser().getPrenom())
                .adresseRamassage(d.getAdresseRamassage())
                .adresseLivraison(d.getAdresseLivraison())
                .description(d.getDescription())
                .statut(d.getStatut())
                .prix(d.getPrix())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .build();
    }
}
