package com.monlivreur.repository;

import com.monlivreur.model.DemandeLivraison;
import com.monlivreur.model.enums.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DemandeLivraisonRepository extends JpaRepository<DemandeLivraison, Long> {
    List<DemandeLivraison> findByClientIdOrderByCreatedAtDesc(Long clientId);
    List<DemandeLivraison> findByLivreurIdOrderByCreatedAtDesc(Long livreurId);
    List<DemandeLivraison> findByLivreurIdAndStatut(Long livreurId, StatutDemande statut);
    boolean existsByClientIdAndLivreurIdAndStatut(Long clientId, Long livreurId, StatutDemande statut);
    boolean existsByClientIdAndLivreurIdAndStatutIn(Long clientId, Long livreurId, Collection<StatutDemande> statuts);
}
