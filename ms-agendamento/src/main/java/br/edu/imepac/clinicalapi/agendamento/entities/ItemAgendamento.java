package br.edu.imepac.clinicalapi.agendamento.entities;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusItemAgendamento;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "item_agendamento")
public class ItemAgendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // medicoId e procedimentoId vêm do administrativo, só o número mesmo
    @Column(nullable = false)
    private Long medicoId;

    @Column(nullable = false)
    private Long procedimentoId;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fim;

    // sala da disponibilidade do médico (ms-administrativo) em que o horário foi encaixado
    private Long salaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusItemAgendamento status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id")
    private Agendamento agendamento;

    // o preço é opcional: nem todo item chega com a composição calculada
    @OneToOne(mappedBy = "itemAgendamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private ComposicaoPreco composicaoPreco;

    public ItemAgendamento() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMedicoId() {
        return medicoId;
    }

    public void setMedicoId(Long medicoId) {
        this.medicoId = medicoId;
    }

    public Long getProcedimentoId() {
        return procedimentoId;
    }

    public void setProcedimentoId(Long procedimentoId) {
        this.procedimentoId = procedimentoId;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public void setFim(LocalDateTime fim) {
        this.fim = fim;
    }

    public Long getSalaId() {
        return salaId;
    }

    public void setSalaId(Long salaId) {
        this.salaId = salaId;
    }

    public StatusItemAgendamento getStatus() {
        return status;
    }

    public void setStatus(StatusItemAgendamento status) {
        this.status = status;
    }

    public Agendamento getAgendamento() {
        return agendamento;
    }

    public void setAgendamento(Agendamento agendamento) {
        this.agendamento = agendamento;
    }

    public ComposicaoPreco getComposicaoPreco() {
        return composicaoPreco;
    }

    public void setComposicaoPreco(ComposicaoPreco composicaoPreco) {
        this.composicaoPreco = composicaoPreco;
        if (composicaoPreco != null) {
            composicaoPreco.setItemAgendamento(this);
        }
    }

    @PrePersist
    void aoCriar() {
        if (status == null) {
            status = StatusItemAgendamento.AGENDADO;
        }
    }

}
