package com.monlivreur.service;

import com.monlivreur.dto.request.AvisRequest;
import com.monlivreur.dto.response.AvisResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.exception.ResourceNotFoundException;
import com.monlivreur.model.Avis;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.repository.AvisRepository;
import com.monlivreur.repository.DemandeLivraisonRepository;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AvisService {

    private final AvisRepository avisRepository;
    private final LivreurRepository livreurRepository;
    private final UserRepository userRepository;
    private final DemandeLivraisonRepository demandeRepository;

    @Transactional
    public AvisResponse ajouterAvis(Long clientId, AvisRequest request) {
        User client = userRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Client non trouvé"));

        if (client.getRole() != Role.CLIENT) {
            throw new BusinessException("Seul un client peut laisser un avis");
        }

        Livreur livreur = livreurRepository.findById(request.getLivreurId())
                .orElseThrow(() -> new ResourceNotFoundException("Livreur non trouvé"));

        boolean aDejaNote = avisRepository.existsByClientIdAndLivreurId(clientId, livreur.getId());
        if (aDejaNote) {
            throw new BusinessException("Vous avez déjà noté ce livreur");
        }

        boolean aLivre = demandeRepository.existsByClientIdAndLivreurIdAndStatut(
                clientId, livreur.getId(), StatutDemande.LIVREE);
        if (!aLivre) {
            throw new BusinessException("Vous ne pouvez noter que les livreurs ayant effectué une livraison");
        }

        Avis avis = Avis.builder()
                .client(client)
                .livreur(livreur)
                .note(request.getNote())
                .commentaire(request.getCommentaire())
                .build();

        avisRepository.save(avis);
        recalculerNoteMoyenne(livreur);

        return toResponse(avis);
    }

    public List<AvisResponse> getAvisByLivreur(Long livreurId) {
        if (!livreurRepository.existsById(livreurId)) {
            throw new ResourceNotFoundException("Livreur non trouvé");
        }
        return avisRepository.findByLivreurIdOrderByCreatedAtDesc(livreurId)
                .stream().map(this::toResponse).toList();
    }

    private void recalculerNoteMoyenne(Livreur livreur) {
        double moyenne = avisRepository.findAverageNoteByLivreurId(livreur.getId())
                .orElse(0.0);
        long nombre = avisRepository.countByLivreurId(livreur.getId());
        livreur.setNoteMoyenne(Math.round(moyenne * 10.0) / 10.0);
        livreur.setNombreAvis((int) nombre);
        livreurRepository.save(livreur);
    }

    private AvisResponse toResponse(Avis a) {
        return AvisResponse.builder()
                .id(a.getId())
                .clientId(a.getClient().getId())
                .clientNom(a.getClient().getNom())
                .clientPrenom(a.getClient().getPrenom())
                .livreurId(a.getLivreur().getId())
                .note(a.getNote())
                .commentaire(a.getCommentaire())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
