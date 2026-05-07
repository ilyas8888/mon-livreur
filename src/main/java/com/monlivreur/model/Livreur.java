package com.monlivreur.model;

import com.monlivreur.model.enums.TypeVehicule;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "livreurs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Livreur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String ville;

    private String adresse;

    @Column(nullable = false)
    private boolean disponible;

    @Enumerated(EnumType.STRING)
    private TypeVehicule typeVehicule;

    @Column(length = 500)
    private String description;

    private Double tarif;

    @Builder.Default
    private Double noteMoyenne = 0.0;

    @Builder.Default
    private Integer nombreAvis = 0;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
