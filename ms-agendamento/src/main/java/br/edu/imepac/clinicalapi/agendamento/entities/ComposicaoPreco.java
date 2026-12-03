package br.edu.imepac.clinicalapi.agendamento.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "composicao_preco")
public class ComposicaoPreco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime calculadoEm;

    // estes três ids são de outros módulos: custo do médico, política de preço e cobertura do convênio
    private Long custoMedicoVigenteId;

    private Long politicaPrecoId;

    private Long coberturaProcedimentoId;

    @Column(precision = 15, scale = 2)
    private BigDecimal custoMedico;

    @Column(precision = 7, scale = 2)
    private BigDecimal percentualAcrescimoMedico;

    @Column(precision = 7, scale = 2)
    private BigDecimal percentualAcrescimoInsumos;

    @Column(precision = 7, scale = 2)
    private BigDecimal percentualCobertura;

    @Column(precision = 15, scale = 2)
    private BigDecimal valorTotal;

    @Column(precision = 15, scale = 2)
    private BigDecimal valorPaciente;

    @Column(precision = 15, scale = 2)
    private BigDecimal valorConvenio;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_agendamento_id", unique = true)
    private ItemAgendamento itemAgendamento;

    @OneToMany(mappedBy = "composicaoPreco", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InsumoPrevisto> insumosPrevistos = new ArrayList<>();

    public ComposicaoPreco() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCalculadoEm() {
        return calculadoEm;
    }

    public void setCalculadoEm(LocalDateTime calculadoEm) {
        this.calculadoEm = calculadoEm;
    }

    public Long getCustoMedicoVigenteId() {
        return custoMedicoVigenteId;
    }

    public void setCustoMedicoVigenteId(Long custoMedicoVigenteId) {
        this.custoMedicoVigenteId = custoMedicoVigenteId;
    }

    public Long getPoliticaPrecoId() {
        return politicaPrecoId;
    }

    public void setPoliticaPrecoId(Long politicaPrecoId) {
        this.politicaPrecoId = politicaPrecoId;
    }

    public Long getCoberturaProcedimentoId() {
        return coberturaProcedimentoId;
    }

    public void setCoberturaProcedimentoId(Long coberturaProcedimentoId) {
        this.coberturaProcedimentoId = coberturaProcedimentoId;
    }

    public BigDecimal getCustoMedico() {
        return custoMedico;
    }

    public void setCustoMedico(BigDecimal custoMedico) {
        this.custoMedico = custoMedico;
    }

    public BigDecimal getPercentualAcrescimoMedico() {
        return percentualAcrescimoMedico;
    }

    public void setPercentualAcrescimoMedico(BigDecimal percentualAcrescimoMedico) {
        this.percentualAcrescimoMedico = percentualAcrescimoMedico;
    }

    public BigDecimal getPercentualAcrescimoInsumos() {
        return percentualAcrescimoInsumos;
    }

    public void setPercentualAcrescimoInsumos(BigDecimal percentualAcrescimoInsumos) {
        this.percentualAcrescimoInsumos = percentualAcrescimoInsumos;
    }

    public BigDecimal getPercentualCobertura() {
        return percentualCobertura;
    }

    public void setPercentualCobertura(BigDecimal percentualCobertura) {
        this.percentualCobertura = percentualCobertura;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public void setValorTotal(BigDecimal valorTotal) {
        this.valorTotal = valorTotal;
    }

    public BigDecimal getValorPaciente() {
        return valorPaciente;
    }

    public void setValorPaciente(BigDecimal valorPaciente) {
        this.valorPaciente = valorPaciente;
    }

    public BigDecimal getValorConvenio() {
        return valorConvenio;
    }

    public void setValorConvenio(BigDecimal valorConvenio) {
        this.valorConvenio = valorConvenio;
    }

    public ItemAgendamento getItemAgendamento() {
        return itemAgendamento;
    }

    public void setItemAgendamento(ItemAgendamento itemAgendamento) {
        this.itemAgendamento = itemAgendamento;
    }

    public List<InsumoPrevisto> getInsumosPrevistos() {
        return insumosPrevistos;
    }

    public void setInsumosPrevistos(List<InsumoPrevisto> insumosPrevistos) {
        this.insumosPrevistos = insumosPrevistos;
    }

    @PrePersist
    void aoCriar() {
        if (calculadoEm == null) {
            calculadoEm = LocalDateTime.now();
        }
    }

    public void adicionarInsumo(InsumoPrevisto insumo) {
        insumosPrevistos.add(insumo);
        insumo.setComposicaoPreco(this);
    }

}
