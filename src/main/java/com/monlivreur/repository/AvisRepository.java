package com.monlivreur.repository;

import com.monlivreur.model.Avis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AvisRepository extends JpaRepository<Avis, Long> {
    List<Avis> findByLivreurIdOrderByCreatedAtDesc(Long livreurId);
    boolean existsByClientIdAndLivreurId(Long clientId, Long livreurId);
    long countByLivreurId(Long livreurId);

    @Query("SELECT AVG(a.note) FROM Avis a WHERE a.livreur.id = :livreurId")
    Optional<Double> findAverageNoteByLivreurId(@Param("livreurId") Long livreurId);
}
