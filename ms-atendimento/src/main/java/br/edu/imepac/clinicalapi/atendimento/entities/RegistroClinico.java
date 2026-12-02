package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "registro_clinico")
@Getter
@Setter
public class RegistroClinico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    @Column(name = "autor_id", nullable = false)
    private Long autorId;

    @Column(name = "registrado_em", nullable = false)
    private LocalDateTime registradoEm;

    @Column(name = "queixa_principal", columnDefinition = "TEXT")
    private String queixaPrincipal;

    @Column(columnDefinition = "TEXT")
    private String anamnese;

    @Column(name = "exame_fisico", columnDefinition = "TEXT")
    private String exameFisico;

    @Column(columnDefinition = "TEXT")
    private String avaliacao;

    @Column(columnDefinition = "TEXT")
    private String conduta;

    @PrePersist
    public void antesDeSalvar() {
        if (registradoEm == null) {
            registradoEm = LocalDateTime.now();
        }
    }
}
