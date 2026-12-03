package br.edu.imepac.clinicalapi.agendamento.entities;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historico_agendamento")
public class HistoricoAgendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long responsavelId;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    // fica nulo no primeiro registro, quando o agendamento é criado
    @Enumerated(EnumType.STRING)
    private StatusAgendamento statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusAgendamento statusNovo;

    @Column(length = 500)
    private String motivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id")
    private Agendamento agendamento;

    public HistoricoAgendamento() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getResponsavelId() {
        return responsavelId;
    }

    public void setResponsavelId(Long responsavelId) {
        this.responsavelId = responsavelId;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public StatusAgendamento getStatusAnterior() {
        return statusAnterior;
    }

    public void setStatusAnterior(StatusAgendamento statusAnterior) {
        this.statusAnterior = statusAnterior;
    }

    public StatusAgendamento getStatusNovo() {
        return statusNovo;
    }

    public void setStatusNovo(StatusAgendamento statusNovo) {
        this.statusNovo = statusNovo;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public Agendamento getAgendamento() {
        return agendamento;
    }

    public void setAgendamento(Agendamento agendamento) {
        this.agendamento = agendamento;
    }

    @PrePersist
    void aoCriar() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }

}
