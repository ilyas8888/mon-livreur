package com.monlivreur.service;

import com.monlivreur.dto.request.LivreurProfileRequest;
import com.monlivreur.dto.response.LivreurResponse;
import com.monlivreur.exception.BusinessException;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LivreurServiceTest {

    @Mock
    private LivreurRepository livreurRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LivreurService livreurService;

    @Test
    void createOrUpdateProfileShouldCreateProfileForLivreur() {
        User user = User.builder()
                .id(1L)
                .nom("Ali")
                .prenom("Karim")
                .telephone("0611111111")
                .role(Role.LIVREUR)
                .build();

        LivreurProfileRequest request = new LivreurProfileRequest();
        request.setVille("Casablanca");
        request.setAdresse("Maarif");
        request.setTypeVehicule(TypeVehicule.MOTO);
        request.setDescription("Livraison rapide");
        request.setTarif(25.0);
        request.setDisponible(true);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(livreurRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(livreurRepository.save(any(Livreur.class))).thenAnswer(invocation -> {
            Livreur livreur = invocation.getArgument(0);
            livreur.setId(5L);
            return livreur;
        });

        LivreurResponse response = livreurService.createOrUpdateProfile(1L, request);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getVille()).isEqualTo("Casablanca");
        assertThat(response.getTypeVehicule()).isEqualTo(TypeVehicule.MOTO);
        assertThat(response.isDisponible()).isTrue();
    }

    @Test
    void createOrUpdateProfileShouldRejectNonLivreurUser() {
        User user = User.builder()
                .id(2L)
                .role(Role.CLIENT)
                .build();

        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> livreurService.createOrUpdateProfile(2L, new LivreurProfileRequest()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Seul un livreur peut créer un profil livreur");
    }

    @Test
    void toggleDisponibiliteShouldInvertFlag() {
        User user = User.builder()
                .id(3L)
                .nom("Sara")
                .prenom("Amine")
                .telephone("0622222222")
                .build();
        Livreur livreur = Livreur.builder()
                .id(6L)
                .user(user)
                .ville("Rabat")
                .typeVehicule(TypeVehicule.VELO)
                .tarif(15.0)
                .disponible(false)
                .noteMoyenne(4.5)
                .nombreAvis(8)
                .build();

        when(livreurRepository.findByUserId(3L)).thenReturn(Optional.of(livreur));
        when(livreurRepository.save(livreur)).thenReturn(livreur);

        LivreurResponse response = livreurService.toggleDisponibilite(3L);

        assertThat(response.isDisponible()).isTrue();
        verify(livreurRepository).save(livreur);
    }

    @Test
    void searchByVilleShouldMapRepositoryPage() {
        User user = User.builder()
                .id(4L)
                .nom("Nora")
                .prenom("B")
                .telephone("0633333333")
                .build();
        Livreur livreur = Livreur.builder()
                .id(8L)
                .user(user)
                .ville("Fes")
                .disponible(true)
                .typeVehicule(TypeVehicule.VOITURE)
                .tarif(40.0)
                .noteMoyenne(4.8)
                .nombreAvis(12)
                .build();

        when(livreurRepository.findByVilleIgnoreCaseAndDisponibleTrue("Fes", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(livreur)));

        var result = livreurService.searchByVille("Fes", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getNom()).isEqualTo("Nora");
    }
}
