package com.monlivreur.service;

import com.monlivreur.dto.request.LivreurProfileRequest;
import com.monlivreur.dto.response.LivreurResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.exception.ResourceNotFoundException;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LivreurService {

    private final LivreurRepository livreurRepository;
    private final UserRepository userRepository;

    @Transactional
    public LivreurResponse createOrUpdateProfile(Long userId, LivreurProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé"));

        if (user.getRole() != Role.LIVREUR) {
            throw new BusinessException("Seul un livreur peut créer un profil livreur");
        }

        Livreur livreur = livreurRepository.findByUserId(userId)
                .orElse(Livreur.builder().user(user).noteMoyenne(0.0).nombreAvis(0).build());

        livreur.setVille(request.getVille());
        livreur.setAdresse(request.getAdresse());
        livreur.setTypeVehicule(request.getTypeVehicule());
        livreur.setDescription(request.getDescription());
        livreur.setTarif(request.getTarif());
        livreur.setDisponible(request.isDisponible());

        return toResponse(livreurRepository.save(livreur));
    }

    @Transactional
    public LivreurResponse toggleDisponibilite(Long userId) {
        Livreur livreur = livreurRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profil livreur non trouvé"));
        livreur.setDisponible(!livreur.isDisponible());
        return toResponse(livreurRepository.save(livreur));
    }

    public Page<LivreurResponse> searchByVille(String ville, Pageable pageable) {
        return livreurRepository.findByVilleIgnoreCaseAndDisponibleTrue(ville, pageable)
                .map(this::toResponse);
    }

    public Page<LivreurResponse> searchByVille(String ville, int page, int size) {
        return searchByVille(ville, PageRequest.of(page, size));
    }

    public java.util.List<LivreurResponse> search(String ville, TypeVehicule typeVehicule) {
        boolean hasVille = ville != null && !ville.isBlank();

        if (hasVille && typeVehicule != null) {
            return livreurRepository.findByVilleIgnoreCaseAndTypeVehiculeAndDisponibleTrueOrderByNoteMoyenneDesc(ville, typeVehicule)
                    .stream().map(this::toResponse).toList();
        }

        if (hasVille) {
            return livreurRepository.findByVilleIgnoreCaseAndDisponibleTrueOrderByNoteMoyenneDesc(ville)
                    .stream().map(this::toResponse).toList();
        }

        if (typeVehicule != null) {
            return livreurRepository.findByTypeVehiculeAndDisponibleTrueOrderByNoteMoyenneDesc(typeVehicule)
                    .stream().map(this::toResponse).toList();
        }

        return livreurRepository.findByDisponibleTrueOrderByNoteMoyenneDesc()
                .stream().map(this::toResponse).toList();
    }

    public java.util.List<LivreurResponse> search(String ville) {
        return search(ville, null);
    }

    public java.util.List<LivreurResponse> search() {
        return search(null, null);
    }

    public java.util.List<LivreurResponse> searchByTypeVehicule(TypeVehicule typeVehicule) {
        if (typeVehicule == null) {
            return livreurRepository.findByDisponibleTrueOrderByNoteMoyenneDesc()
                    .stream().map(this::toResponse).toList();
        }
        return livreurRepository.findByTypeVehiculeAndDisponibleTrueOrderByNoteMoyenneDesc(typeVehicule)
                .stream().map(this::toResponse).toList();
    }

    public LivreurResponse getLivreurById(Long id) {
        return toResponse(livreurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livreur non trouvé")));
    }

    public LivreurResponse toResponse(Livreur l) {
        return LivreurResponse.builder()
                .id(l.getId())
                .userId(l.getUser().getId())
                .nom(l.getUser().getNom())
                .prenom(l.getUser().getPrenom())
                .telephone(l.getUser().getTelephone())
                .ville(l.getVille())
                .adresse(l.getAdresse())
                .disponible(l.isDisponible())
                .typeVehicule(l.getTypeVehicule())
                .description(l.getDescription())
                .tarif(l.getTarif())
                .noteMoyenne(l.getNoteMoyenne())
                .nombreAvis(l.getNombreAvis())
                .build();
    }
}
