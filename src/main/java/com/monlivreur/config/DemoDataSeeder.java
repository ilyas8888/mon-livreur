package com.monlivreur.config;

import com.monlivreur.model.Avis;
import com.monlivreur.model.DemandeLivraison;
import com.monlivreur.model.Livreur;
import com.monlivreur.model.User;
import com.monlivreur.model.enums.Role;
import com.monlivreur.model.enums.StatutDemande;
import com.monlivreur.model.enums.TypeVehicule;
import com.monlivreur.repository.AvisRepository;
import com.monlivreur.repository.DemandeLivraisonRepository;
import com.monlivreur.repository.LivreurRepository;
import com.monlivreur.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final LivreurRepository livreurRepository;
    private final DemandeLivraisonRepository demandeLivraisonRepository;
    private final AvisRepository avisRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${demo.seed.enabled:false}")
    private boolean demoSeedEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        if (!demoSeedEnabled) {
            return;
        }

        User client = ensureUser(
                "client.demo@monlivreur.local",
                "Client",
                "Demo",
                "0600000001",
                Role.CLIENT
        );

        User livreurUser = ensureUser(
                "livreur.demo@monlivreur.local",
                "Livreur",
                "Demo",
                "0600000002",
                Role.LIVREUR
        );

        ensureUser(
                "admin.demo@monlivreur.local",
                "Admin",
                "Demo",
                "0600000003",
                Role.ADMIN
        );

        Livreur livreur = ensureLivreur(livreurUser);
        ensureDeliveredDemande(client, livreur);
        ensureAvis(client, livreur);

        log.info("Jeu de données de démonstration prêt : client={}, livreur={}, admin={}",
                client.getEmail(), livreurUser.getEmail(), "admin.demo@monlivreur.local");
    }

    private User ensureUser(String email, String nom, String prenom, String telephone, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .nom(nom)
                        .prenom(prenom)
                        .email(email)
                        .password(passwordEncoder.encode("secret123"))
                        .telephone(telephone)
                        .role(role)
                        .build()));
    }

    private Livreur ensureLivreur(User livreurUser) {
        return livreurRepository.findByUserId(livreurUser.getId())
                .orElseGet(() -> livreurRepository.save(Livreur.builder()
                        .user(livreurUser)
                        .ville("Casablanca")
                        .adresse("Maarif")
                        .disponible(true)
                        .typeVehicule(TypeVehicule.MOTO)
                        .description("Livreur de démonstration prêt pour les tests manuels")
                        .tarif(25.0)
                        .noteMoyenne(5.0)
                        .nombreAvis(1)
                        .build()));
    }

    private void ensureDeliveredDemande(User client, Livreur livreur) {
        boolean deliveredExists = demandeLivraisonRepository.existsByClientIdAndLivreurIdAndStatut(
                client.getId(),
                livreur.getId(),
                StatutDemande.LIVREE
        );

        if (deliveredExists) {
            return;
        }

        demandeLivraisonRepository.save(DemandeLivraison.builder()
                .client(client)
                .livreur(livreur)
                .adresseRamassage("Bd Zerktouni")
                .adresseLivraison("Ain Diab")
                .description("Livraison de démonstration déjà terminée")
                .statut(StatutDemande.LIVREE)
                .prix(25.0)
                .build());
    }

    private void ensureAvis(User client, Livreur livreur) {
        boolean avisExists = avisRepository.existsByClientIdAndLivreurId(client.getId(), livreur.getId());
        if (avisExists) {
            return;
        }

        avisRepository.save(Avis.builder()
                .client(client)
                .livreur(livreur)
                .note(5)
                .commentaire("Service rapide et professionnel")
                .build());

        livreur.setNoteMoyenne(5.0);
        livreur.setNombreAvis((int) avisRepository.countByLivreurId(livreur.getId()));
        livreurRepository.save(livreur);
    }
}
