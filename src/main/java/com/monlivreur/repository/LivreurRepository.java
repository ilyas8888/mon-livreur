package com.monlivreur.repository;

import com.monlivreur.model.Livreur;
import com.monlivreur.model.enums.TypeVehicule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LivreurRepository extends JpaRepository<Livreur, Long> {
    Optional<Livreur> findByUserId(Long userId);
    Page<Livreur> findByVilleIgnoreCaseAndDisponibleTrue(String ville, Pageable pageable);
    List<Livreur> findByVilleIgnoreCaseAndDisponibleTrueOrderByNoteMoyenneDesc(String ville);
    List<Livreur> findByVilleIgnoreCaseAndTypeVehiculeAndDisponibleTrueOrderByNoteMoyenneDesc(String ville, TypeVehicule typeVehicule);
    List<Livreur> findByTypeVehiculeAndDisponibleTrueOrderByNoteMoyenneDesc(TypeVehicule typeVehicule);
    List<Livreur> findByDisponibleTrueOrderByNoteMoyenneDesc();
}
