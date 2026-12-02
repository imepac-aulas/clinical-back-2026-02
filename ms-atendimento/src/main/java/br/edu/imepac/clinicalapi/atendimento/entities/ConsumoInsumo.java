package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "consumo_insumo")
@Getter
@Setter
public class ConsumoInsumo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    @Column(name = "insumo_id", nullable = false)
    private Long insumoId;

    @Column(name = "responsavel_id", nullable = false)
    private Long responsavelId;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "registrado_em", nullable = false)
    private LocalDateTime registradoEm;

    @Column(columnDefinition = "TEXT")
    private String justificativa;

    @PrePersist
    public void antesDeSalvar() {
        if (registradoEm == null) {
            registradoEm = LocalDateTime.now();
        }
    }
}
