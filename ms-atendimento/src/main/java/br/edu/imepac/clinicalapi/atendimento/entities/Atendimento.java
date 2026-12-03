package br.edu.imepac.clinicalapi.atendimento.entities;

import jakarta.persistence.*;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.StatusAtendimento;
import br.edu.imepac.clinicalapi.atendimento.entities.enums.TipoAtendimento;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "atendimento")
@Getter
@Setter
public class Atendimento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prontuario_id", nullable = false)
    private Prontuario prontuario;

    @Column(name = "paciente_id", nullable = false)
    private Long pacienteId;

    @Column(name = "item_agendamento_id")
    private Long itemAgendamentoId;

    @Column(name = "medico_id", nullable = false)
    private Long medicoId;

    @Column(name = "procedimento_id")
    private Long procedimentoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoAtendimento tipo;

    @Column(nullable = false)
    private LocalDateTime inicio;

    private LocalDateTime fim;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusAtendimento status;

    @Column(name = "queixa_principal", columnDefinition = "TEXT")
    private String queixaPrincipal;

    @Column(columnDefinition = "TEXT")
    private String observacoes;

    @PrePersist
    public void antesDeSalvar() {
        if (inicio == null) {
            inicio = LocalDateTime.now();
        }
        if (status == null) {
            status = StatusAtendimento.EM_ANDAMENTO;
        }
    }
}
