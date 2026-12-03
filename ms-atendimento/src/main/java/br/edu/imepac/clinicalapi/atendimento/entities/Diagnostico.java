package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.GravidadeDiagnostico;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "diagnostico")
@Getter
@Setter
public class Diagnostico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "atendimento_id", nullable = false)
    private Atendimento atendimento;

    @Column(name = "paciente_id", nullable = false)
    private Long pacienteId;

    @Column(name = "medico_id", nullable = false)
    private Long medicoId;

    @Column(name = "data_diagnostico", nullable = false)
    private LocalDateTime dataDiagnostico;

    @Column(name = "cid10", length = 10)
    private String cid10;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private GravidadeDiagnostico gravidade;

    @PrePersist
    public void antesDeSalvar() {
        if (dataDiagnostico == null) {
            dataDiagnostico = LocalDateTime.now();
        }
    }
}
