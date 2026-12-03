package br.edu.imepac.clinicalapi.agendamento.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "insumo_previsto")
public class InsumoPrevisto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // insumoId é do cadastro de insumos do ms-administrativo (GET /insumos/{id})
    @Column(nullable = false)
    private Long insumoId;

    private String unidadeMedida;

    @Column(precision = 15, scale = 3)
    private BigDecimal quantidade;

    @Column(precision = 15, scale = 2)
    private BigDecimal custoUnitario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "composicao_preco_id")
    private ComposicaoPreco composicaoPreco;

    public InsumoPrevisto() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInsumoId() {
        return insumoId;
    }

    public void setInsumoId(Long insumoId) {
        this.insumoId = insumoId;
    }

    public String getUnidadeMedida() {
        return unidadeMedida;
    }

    public void setUnidadeMedida(String unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    public void setCustoUnitario(BigDecimal custoUnitario) {
        this.custoUnitario = custoUnitario;
    }

    public ComposicaoPreco getComposicaoPreco() {
        return composicaoPreco;
    }

    public void setComposicaoPreco(ComposicaoPreco composicaoPreco) {
        this.composicaoPreco = composicaoPreco;
    }

}
