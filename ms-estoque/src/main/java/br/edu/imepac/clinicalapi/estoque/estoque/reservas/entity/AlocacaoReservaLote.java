package br.edu.imepac.clinicalapi.estoque.estoque.reservas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** Distribuição da quantidade de um item reservado entre os lotes (LoteEstoque, módulo 2). */
@Entity
@Table(name = "alocacao_reserva_lote")
@Getter
@Setter
public class AlocacaoReservaLote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_reserva_id", nullable = false)
    private ItemReserva itemReserva;

    /** ID do lote (pertence ao módulo da Pessoa 2). */
    @Column(name = "lote_estoque_id", nullable = false)
    private UUID loteEstoqueId;

    @Column(name = "quantidade_alocada", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantidadeAlocada;
}
