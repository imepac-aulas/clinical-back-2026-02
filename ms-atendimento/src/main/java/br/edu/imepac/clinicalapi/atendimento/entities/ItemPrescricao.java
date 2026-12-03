package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "item_prescricao")
@Getter
@Setter
public class ItemPrescricao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescricao_id", nullable = false)
    private Prescricao prescricao;

    @Column(nullable = false)
    private String medicamento;

    @Column(nullable = false, length = 100)
    private String dosagem;

    @Column(nullable = false, length = 100)
    private String frequencia;

    @Column(length = 100)
    private String duracao;

    @Column(name = "via_administracao", length = 50)
    private String viaAdministracao;
}
