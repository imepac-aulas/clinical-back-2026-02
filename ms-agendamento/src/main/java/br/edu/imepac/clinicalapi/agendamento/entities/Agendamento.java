package br.edu.imepac.clinicalapi.agendamento.entities;

import br.edu.imepac.clinicalapi.agendamento.entities.enums.StatusAgendamento;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agendamento")
public class Agendamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // pacienteId, atendenteId e convenioId são de outros microsserviços (administrativo).
    // Guardamos só o número, por isso não tem @ManyToOne aqui.
    @Column(nullable = false)
    private Long pacienteId;

    @Column(nullable = false)
    private Long atendenteId;

    private Long convenioId;

    private String numeroCarteirinha;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusAgendamento status;

    @Column(length = 1000)
    private String observacoes;

    // itens e histórico são salvos e apagados junto com o agendamento (cascade)
    @OneToMany(mappedBy = "agendamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemAgendamento> itens = new ArrayList<>();

    @OneToMany(mappedBy = "agendamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HistoricoAgendamento> historico = new ArrayList<>();

    public Agendamento() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(Long pacienteId) {
        this.pacienteId = pacienteId;
    }

    public Long getAtendenteId() {
        return atendenteId;
    }

    public void setAtendenteId(Long atendenteId) {
        this.atendenteId = atendenteId;
    }

    public Long getConvenioId() {
        return convenioId;
    }

    public void setConvenioId(Long convenioId) {
        this.convenioId = convenioId;
    }

    public String getNumeroCarteirinha() {
        return numeroCarteirinha;
    }

    public void setNumeroCarteirinha(String numeroCarteirinha) {
        this.numeroCarteirinha = numeroCarteirinha;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public StatusAgendamento getStatus() {
        return status;
    }

    public void setStatus(StatusAgendamento status) {
        this.status = status;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public List<ItemAgendamento> getItens() {
        return itens;
    }

    public void setItens(List<ItemAgendamento> itens) {
        this.itens = itens;
    }

    public List<HistoricoAgendamento> getHistorico() {
        return historico;
    }

    public void setHistorico(List<HistoricoAgendamento> historico) {
        this.historico = historico;
    }

    // se não vier preenchido, nasce AGENDADO e com a data de agora
    @PrePersist
    void aoCriar() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
        if (status == null) {
            status = StatusAgendamento.AGENDADO;
        }
    }

    // usar esse método pra ligar o item, senão o item fica sem o agendamento
    public void adicionarItem(ItemAgendamento item) {
        itens.add(item);
        item.setAgendamento(this);
    }

    public void adicionarHistorico(HistoricoAgendamento registro) {
        historico.add(registro);
        registro.setAgendamento(this);
    }

}
